import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { AlertCircle, ArrowLeft, CheckCircle2, Save, X } from 'lucide-react'
import { trainingTrackerApi } from '../../../services/platformApi'
import type { TrainingDailyLog, TrainingEnrollment } from '../../../services/apiTypes'
import { apiErrorMessage } from '../../../services/apiError'
import { TrackerBadge, WorkStatusBadge } from './EmployeeTrackerPage'

type TrackerToast = { kind: 'success' | 'error'; title: string; message?: string }

export function EmployeeTrackerDetailPage() {
  const { enrollmentId } = useParams()
  const id = Number(enrollmentId)
  const [enrollment, setEnrollment] = useState<TrainingEnrollment | null>(null)
  const [logs, setLogs] = useState<TrainingDailyLog[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [saving, setSaving] = useState(false)
  const [reload, setReload] = useState(0)
  const [toast, setToast] = useState<TrackerToast | null>(null)
  const todayLog = useMemo(() => logs.find((log) => log.editable), [logs])

  useEffect(() => {
    if (!toast) return
    const timeout = window.setTimeout(() => setToast(null), 4500)
    return () => window.clearTimeout(timeout)
  }, [toast])

  useEffect(() => {
    let active = true
    setLoading(true); setError('')
    Promise.all([trainingTrackerApi.myEnrollment(id), trainingTrackerApi.myLogs(id)])
      .then(([item, entries]) => { if (active) { setEnrollment(item); setLogs(entries) } })
      .catch((cause) => { if (active) setError(apiErrorMessage(cause)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [id, reload])

  async function submitLog(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); setSaving(true); setError(''); setNotice('')
    const data = new FormData(event.currentTarget)
    const request = {
      topicsCovered: String(data.get('topicsCovered')).trim(),
      learningSummary: String(data.get('learningSummary')).trim(),
      hoursWorked: Number(data.get('hoursWorked')),
      workStatus: String(data.get('workStatus')) as 'BENCH' | 'DEPLOYED',
      blockers: String(data.get('blockers')).trim() || null,
    }
    try {
      if (todayLog) await trainingTrackerApi.updateLog(id, todayLog.id, request)
      else await trainingTrackerApi.createLog(id, request)
      setNotice('Daily progress saved.')
      setToast({ kind: 'success', title: 'Updated! Keep going 🚀' })
      setReload((n) => n + 1)
    } catch (cause) {
      const message = apiErrorMessage(cause)
      const duplicateToday = /already been submitted for today|already received for today|daily progress entry already exists/i.test(message)
      const displayMessage = duplicateToday
        ? 'Uh! Your entry is already received for today.'
        : message
      setError(displayMessage)
      setToast({
        kind: 'error',
        title: displayMessage,
        message: duplicateToday ? 'Your daily update is already on file. Refresh the tracker to view it.' : message,
      })
    } finally { setSaving(false) }
  }

  async function complete() {
    if (!window.confirm('Mark this training module as completed? Your daily records will become read-only.')) return
    setError(''); setNotice('')
    try { await trainingTrackerApi.complete(id); setNotice('Training marked as completed.'); setReload((n) => n + 1) }
    catch (cause) { setError(apiErrorMessage(cause)) }
  }

  return <div className="mx-auto max-w-7xl space-y-6">
    {toast && <div className={`fixed right-4 top-4 z-[100] flex w-[min(26rem,calc(100vw-2rem))] items-start gap-3 rounded-xl border-l-4 bg-white p-4 shadow-xl ${toast.kind === 'success' ? 'border-emerald-500' : 'border-amber-500'}`} role={toast.kind === 'error' ? 'alert' : 'status'} aria-live={toast.kind === 'error' ? 'assertive' : 'polite'}>
      <span className={`mt-0.5 shrink-0 ${toast.kind === 'success' ? 'text-emerald-600' : 'text-amber-600'}`}>{toast.kind === 'success' ? <CheckCircle2 size={21} aria-hidden="true" /> : <AlertCircle size={21} aria-hidden="true" />}</span>
      <div className="min-w-0 flex-1"><p className="text-sm font-bold text-slate-900">{toast.title}</p>{toast.message && <p className="mt-1 text-xs leading-5 text-slate-600">{toast.message}</p>}</div>
      <button type="button" onClick={() => setToast(null)} aria-label="Dismiss notification" className="rounded-md p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700"><X size={16} aria-hidden="true" /></button>
    </div>}
    <Link to="/employee/tracker" className="inline-flex items-center gap-2 text-sm font-semibold text-brand-primary hover:underline"><ArrowLeft size={16} /> My trackers</Link>
    {error && <p role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">{error}</p>}
    {notice && <p role="status" className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">{notice}</p>}
    {loading ? <p role="status" className="rounded-xl bg-white p-8 text-center text-sm text-slate-500">Loading tracker…</p> : !enrollment ? <p className="rounded-xl bg-white p-8 text-center">Tracker not found.</p> : <>
      <header className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm sm:p-7"><div className="flex flex-wrap items-start justify-between gap-4"><div><p className="text-xs font-semibold uppercase tracking-wide text-brand-primary">Training tracker</p><h1 className="mt-1 text-2xl font-semibold sm:text-3xl">{enrollment.moduleName}</h1></div><TrackerBadge tracker={enrollment} /></div><div className="mt-5 grid gap-4 sm:grid-cols-4"><Summary label="Start date" value={enrollment.startDate} /><Summary label="Expected completion" value={enrollment.targetEndDate} /><div><p className="text-xs text-slate-500">Current work status</p><div className="mt-1"><WorkStatusBadge status={enrollment.workStatus} /></div></div><Summary label="Submitted updates" value={String(enrollment.dailyUpdateCount)} /></div>{enrollment.status === 'IN_PROGRESS' && <button type="button" onClick={() => void complete()} className="mt-5 inline-flex items-center gap-2 rounded-lg border border-emerald-300 px-3 py-2 text-sm font-semibold text-emerald-800 hover:bg-emerald-50"><CheckCircle2 size={16} /> Mark module completed</button>}</header>
      {enrollment.status === 'IN_PROGRESS' && <DailyEntryForm key={todayLog?.id ?? `new-${reload}`} log={todayLog} saving={saving} onSubmit={submitLog} />}
      {enrollment.status !== 'IN_PROGRESS' && <p className="rounded-lg border border-slate-200 bg-slate-50 p-4 text-sm text-slate-600">This tracker is read-only because its enrollment is {enrollment.status.toLowerCase().replace('_', ' ')}.</p>}
      <section className="space-y-3"><div><h2 className="text-lg font-semibold">Daily activity history</h2><p className="mt-1 text-sm text-slate-500">Entries are dated by the server using India Standard Time. Past entries are read-only.</p></div>{logs.length === 0 ? <p className="rounded-xl border border-dashed border-slate-300 bg-white p-8 text-center text-sm text-slate-500">No daily updates yet. Your first entry will be created when you save today’s activity.</p> : <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm"><table className="min-w-[1300px] table-fixed border-collapse text-left text-xs"><thead className="bg-slate-50 text-slate-600"><tr>{['Date', 'Day', 'Topics covered', 'Learning summary', 'Actual worked hours', 'Work status', 'Blockers / doubts', 'Submitted at', 'Entry status'].map((heading) => <th key={heading} className="border-b border-slate-200 px-3 py-3 font-semibold">{heading}</th>)}</tr></thead><tbody className="divide-y divide-slate-100">{logs.map((log) => <DailyEntryRow key={log.id} log={log} />)}</tbody></table></div>}</section>
    </>}
  </div>
}

function Summary({ label, value }: { label: string; value: string }) { return <div><p className="text-xs text-slate-500">{label}</p><p className="mt-1 text-sm font-semibold text-slate-900">{value}</p></div> }

function DailyEntryForm({ log, saving, onSubmit }: { log?: TrainingDailyLog; saving: boolean; onSubmit: (event: FormEvent<HTMLFormElement>) => void }) {
  return <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><div className="flex flex-wrap items-start justify-between gap-3"><div><h2 className="text-lg font-semibold">{log ? 'Edit today’s update' : 'Submit today’s update'}</h2><p className="mt-1 text-sm text-slate-500">The server assigns the date and enforces the daily submission limit.</p></div>{log && <span className="rounded-full bg-amber-50 px-2.5 py-1 text-xs font-semibold text-amber-800">Editable today only</span>}</div><form onSubmit={onSubmit} className="mt-4 grid gap-4 md:grid-cols-2"><label className="text-sm font-medium">Topics covered<textarea name="topicsCovered" required maxLength={2000} rows={2} defaultValue={log?.topicsCovered ?? ''} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2" /></label><label className="text-sm font-medium">Learning summary<textarea name="learningSummary" required maxLength={5000} rows={2} defaultValue={log?.learningSummary ?? ''} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2" /></label><label className="text-sm font-medium">Actual worked hours<input name="hoursWorked" required type="number" min="0" max="24" step="0.25" defaultValue={log?.hoursWorked ?? ''} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2" /><span className="mt-1 block text-xs font-normal text-slate-500">Enter the actual hours spent on training today.</span></label><label className="text-sm font-medium">Work status<select name="workStatus" required defaultValue={log?.workStatus ?? ''} className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2"><option value="" disabled>Select your status</option><option value="BENCH">Bench</option><option value="DEPLOYED">Deployed</option></select></label><label className="text-sm font-medium md:col-span-2">Blockers / doubts<textarea name="blockers" maxLength={3000} rows={2} defaultValue={log?.blockers ?? ''} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2" /></label><button disabled={saving} className="inline-flex w-fit items-center gap-2 rounded-lg bg-brand-primary px-4 py-2.5 text-sm font-semibold text-white disabled:opacity-60"><Save size={16} />{saving ? 'Saving…' : 'Save daily update'}</button></form></section>
}

function DailyEntryRow({ log }: { log: TrainingDailyLog }) {
  return <tr className="align-top text-slate-700"><td className="px-3 py-3">{log.logDate}</td><td className="px-3 py-3">{log.dayNumber}</td><td className="whitespace-pre-wrap px-3 py-3">{log.topicsCovered}</td><td className="whitespace-pre-wrap px-3 py-3">{log.learningSummary}</td><td className="px-3 py-3">{log.hoursWorked}</td><td className="px-3 py-3"><WorkStatusBadge status={log.workStatus} /></td><td className="whitespace-pre-wrap px-3 py-3">{log.blockers || '—'}</td><td className="px-3 py-3">{new Date(log.submittedAt).toLocaleString()}</td><td className="px-3 py-3">{log.editable ? 'Editable today' : 'Read only'}<div className="mt-2 border-t border-slate-100 pt-2 text-slate-500"><strong className="text-slate-700">Manager remarks</strong>{log.remarks.length ? log.remarks.map((remark) => <p key={remark.id} className="mt-1">{remark.managerName} · {new Date(remark.createdAt).toLocaleString()}: {remark.remark}</p>) : <p className="mt-1">None</p>}</div></td></tr>
}
