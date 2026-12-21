import { useEffect, useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, MessageSquareText, RefreshCw } from 'lucide-react'
import { trainingTrackerApi } from '../../../services/platformApi'
import type { TrainingDailyLog, TrainingEnrollment } from '../../../services/apiTypes'
import { apiErrorMessage } from '../../../services/apiError'
import { TrackerBadge, WorkStatusBadge } from '../../employee/tracker/EmployeeTrackerPage'

export function ManagerTrainingTrackerDetailPage() {
  const { enrollmentId } = useParams()
  const id = Number(enrollmentId)
  const [enrollment, setEnrollment] = useState<TrainingEnrollment | null>(null)
  const [logs, setLogs] = useState<TrainingDailyLog[]>([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [refresh, setRefresh] = useState(0)

  useEffect(() => {
    let active = true
    async function load() {
      try {
        const [item, entries] = await Promise.all([trainingTrackerApi.managerEnrollment(id), trainingTrackerApi.managerLogs(id)])
        if (active) { setEnrollment(item); setLogs(entries); setError('') }
      } catch (cause) { if (active) setError(apiErrorMessage(cause)) }
      finally { if (active) setLoading(false) }
    }
    void load()
    const interval = window.setInterval(() => { void load() }, 30_000)
    return () => { active = false; window.clearInterval(interval) }
  }, [id, refresh])

  return <div className="mx-auto max-w-7xl space-y-6">
    <Link to="/manager/training-monitoring" className="inline-flex items-center gap-2 text-sm font-semibold text-brand-primary hover:underline"><ArrowLeft size={16} /> Training Monitoring</Link>
    {error && <p role="alert" className="rounded-lg bg-red-50 p-4 text-sm text-red-800">{error}</p>}
    {loading ? <p role="status" className="rounded-xl bg-white p-8 text-center text-sm text-slate-500">Loading employee tracker…</p> : !enrollment ? <p className="rounded-xl bg-white p-8 text-center">Enrollment not found.</p> : <>
      <header className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
        <div className="flex flex-wrap justify-between gap-3"><div><p className="text-xs font-semibold uppercase tracking-wide text-brand-primary">Employee tracker</p><h1 className="mt-1 text-2xl font-semibold">{enrollment.employeeName} · {enrollment.moduleName}</h1><p className="mt-1 text-sm text-slate-500">{enrollment.employeeEmail}{enrollment.employeeCode ? ` · ${enrollment.employeeCode}` : ''}{enrollment.department ? ` · ${enrollment.department}` : ''}{enrollment.jobTitle ? ` · ${enrollment.jobTitle}` : ''}</p></div><div className="flex items-start gap-3"><TrackerBadge tracker={enrollment} /><button type="button" onClick={() => setRefresh((n) => n + 1)} aria-label="Refresh tracker" className="rounded-lg border p-2"><RefreshCw size={16} /></button></div></div>
        <div className="mt-5 grid gap-4 sm:grid-cols-5"><Summary label="Start date" value={enrollment.startDate} /><Summary label="Expected completion" value={enrollment.targetEndDate} /><div><p className="text-xs text-slate-500">Current work status</p><div className="mt-1"><WorkStatusBadge status={enrollment.workStatus} /></div></div><Summary label="Daily updates" value={String(enrollment.dailyUpdateCount)} /><Summary label="Last update" value={enrollment.lastUpdateDate ?? '—'} /></div>
        {enrollment.status === 'IN_PROGRESS' && <p className="mt-3 text-xs text-slate-500">{enrollment.missingDailyUpdate ? 'No update submitted today.' : 'An update has been submitted today.'}</p>}
      </header>
      <section className="space-y-3"><div><h2 className="text-lg font-semibold">Daily activity</h2><p className="mt-1 text-sm text-slate-500">Employee-submitted records are read-only. Manager remarks are stored separately.</p></div>
        {logs.length ? <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm"><table className="min-w-[1450px] w-full text-left text-xs"><thead className="bg-slate-50 text-slate-600"><tr>{['Date', 'Day', 'Topics covered', 'Learning summary', 'Actual worked hours', 'Work status', 'Blockers / doubts', 'Submitted at', 'Entry status', 'Manager remarks'].map((heading) => <th key={heading} className="border-b px-3 py-3 font-semibold">{heading}</th>)}</tr></thead><tbody className="divide-y divide-slate-100">{logs.map((log) => <ManagerLogRow key={log.id} log={log} onAdded={() => setRefresh((n) => n + 1)} />)}</tbody></table></div> : <p className="rounded-xl border border-dashed border-slate-300 bg-white p-8 text-center text-sm text-slate-500">No daily updates have been submitted yet.</p>}
      </section>
    </>}
  </div>
}

function Summary({ label, value }: { label: string; value: string }) { return <div><p className="text-xs text-slate-500">{label}</p><p className="mt-1 text-sm font-semibold">{value}</p></div> }

function ManagerLogRow({ log, onAdded }: { log: TrainingDailyLog; onAdded: () => void }) {
  return <tr className="align-top text-slate-700"><td className="px-3 py-3">{log.logDate}</td><td className="px-3 py-3">{log.dayNumber}</td><td className="whitespace-pre-wrap px-3 py-3">{log.topicsCovered}</td><td className="whitespace-pre-wrap px-3 py-3">{log.learningSummary}</td><td className="px-3 py-3">{log.hoursWorked}</td><td className="px-3 py-3"><WorkStatusBadge status={log.workStatus} /></td><td className="whitespace-pre-wrap px-3 py-3">{log.blockers || '—'}</td><td className="px-3 py-3">{new Date(log.submittedAt).toLocaleString()}</td><td className="px-3 py-3">Read-only manager view</td><td className="min-w-64 px-3 py-3"><ManagerRemarkForm log={log} onAdded={onAdded} /><div className="mt-2 space-y-1">{log.remarks.map((remark) => <p key={remark.id} className="rounded bg-slate-50 p-2"><strong>{remark.managerName}</strong> · {new Date(remark.createdAt).toLocaleString()}<br />{remark.remark}</p>)}</div></td></tr>
}

function ManagerRemarkForm({ log, onAdded }: { log: TrainingDailyLog; onAdded: () => void }) {
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = event.currentTarget
    const remark = String(new FormData(form).get('remark') ?? '').trim()
    setSaving(true); setError('')
    try { await trainingTrackerApi.addRemark(log.id, remark); form.reset(); onAdded() }
    catch (cause) { setError(apiErrorMessage(cause)) }
    finally { setSaving(false) }
  }
  return <form onSubmit={(event) => void submit(event)} className="space-y-1"><label className="sr-only" htmlFor={`remark-${log.id}`}>Add manager remark</label><textarea id={`remark-${log.id}`} name="remark" required maxLength={2000} rows={2} placeholder="Add manager feedback…" className="w-full rounded border border-slate-300 p-2" /><button disabled={saving} className="inline-flex items-center gap-1 rounded bg-brand-primary px-2 py-1.5 text-[11px] font-semibold text-white disabled:opacity-60"><MessageSquareText size={13} />{saving ? 'Saving…' : 'Add remark'}</button>{error && <p role="alert" className="text-[11px] text-red-700">{error}</p>}</form>
}
