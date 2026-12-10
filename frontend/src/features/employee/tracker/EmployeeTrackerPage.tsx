import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight, ChartNoAxesColumnIncreasing } from 'lucide-react'
import { trainingTrackerApi } from '../../../services/platformApi'
import type { TrainingEnrollment, TrainingWorkStatus } from '../../../services/apiTypes'
import { apiErrorMessage } from '../../../services/apiError'

export function EmployeeTrackerPage() {
  const [items, setItems] = useState<TrainingEnrollment[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reload, setReload] = useState(0)
  const load = useCallback(() => {
    let active = true
    setLoading(true); setError('')
    trainingTrackerApi.myEnrollments().then((result) => { if (active) setItems(result) })
      .catch((cause) => { if (active) setError(apiErrorMessage(cause)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])
  useEffect(() => load(), [load, reload])
  const active = items.filter((item) => item.status === 'IN_PROGRESS')
  const completed = items.filter((item) => item.status === 'COMPLETED')
  return <div className="mx-auto max-w-6xl space-y-7">
    <header><p className="text-sm font-semibold text-brand-primary">Employee workspace</p><h1 className="mt-1 text-3xl font-semibold tracking-tight">My Training Trackers</h1><p className="mt-2 max-w-2xl text-sm leading-6 text-slate-600">Track your learning progress, submit a daily update, and review manager feedback.</p></header>
    {error && <div role="alert" className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-800">{error}<button type="button" onClick={() => setReload((n) => n + 1)} className="ml-3 font-semibold underline">Retry</button></div>}
    {loading ? <p role="status" className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">Loading your trackers…</p> : items.length === 0 ? <section className="rounded-xl border border-dashed border-slate-300 bg-white px-6 py-14 text-center"><ChartNoAxesColumnIncreasing className="mx-auto text-brand-primary" size={28} /><h2 className="mt-3 text-lg font-semibold">No training trackers yet</h2><p className="mx-auto mt-2 max-w-md text-sm leading-6 text-slate-600">Open a published module and choose Start Module to begin tracking your progress.</p><Link to="/employee/training" className="mt-4 inline-flex rounded-lg bg-brand-primary px-4 py-2.5 text-sm font-semibold text-white">Browse modules</Link></section> : <>
      <TrackerSection title="Active training" trackers={active} />
      <TrackerSection title="Completed training" trackers={completed} />
    </>}
  </div>
}

function TrackerSection({ title, trackers }: { title: string; trackers: TrainingEnrollment[] }) {
  return <section className="space-y-3"><h2 className="text-lg font-semibold">{title}<span className="ml-2 rounded-full bg-slate-100 px-2 py-0.5 text-xs text-slate-600">{trackers.length}</span></h2>{trackers.length === 0 ? <p className="rounded-xl border border-slate-200 bg-white p-5 text-sm text-slate-500">No trackers in this section.</p> : <div className="grid gap-4 md:grid-cols-2">{trackers.map((tracker) => <Link key={tracker.id} to={`/employee/tracker/${tracker.id}`} className="group rounded-xl border border-slate-200 bg-white p-5 shadow-sm transition hover:border-brand-primary/50 hover:shadow-md"><div className="flex items-start justify-between gap-3"><div><h3 className="font-semibold text-slate-900">{tracker.moduleName}</h3><p className="mt-1 text-xs text-slate-500">Started {tracker.startDate} · Expected {tracker.targetEndDate}</p></div><TrackerBadge tracker={tracker} /></div><div className="mt-4 flex items-center justify-between text-sm"><span className="text-slate-600">Current work status</span><WorkStatusBadge status={tracker.workStatus} /></div><div className="mt-4 flex items-center justify-between text-xs text-slate-500"><span>{tracker.dailyUpdateCount} daily {tracker.dailyUpdateCount === 1 ? 'update' : 'updates'}{tracker.lastUpdateDate ? ` · Last update ${tracker.lastUpdateDate}` : ''}</span><ArrowRight size={16} className="text-brand-primary transition group-hover:translate-x-1" /></div></Link>)}</div>}</section>
}

export function WorkStatusBadge({ status }: { status: TrainingWorkStatus | null }) {
  if (!status) return <span className="rounded-full bg-slate-100 px-2.5 py-1 text-xs font-medium text-slate-600">Not recorded</span>
  return <span className={`rounded-full px-2.5 py-1 text-xs font-semibold ${status === 'DEPLOYED' ? 'bg-emerald-50 text-emerald-700' : 'bg-amber-50 text-amber-800'}`}>{status === 'DEPLOYED' ? 'Deployed' : 'Bench'}</span>
}

export function TrackerBadge({ tracker }: { tracker: TrainingEnrollment }) {
  return <span className="inline-flex flex-wrap gap-1.5">{tracker.status === 'COMPLETED'
    ? <span className="rounded-full bg-emerald-50 px-2.5 py-1 text-xs font-semibold text-emerald-700">Completed</span>
    : tracker.status === 'PAUSED'
      ? <span className="rounded-full bg-slate-100 px-2.5 py-1 text-xs font-semibold text-slate-700">Paused</span>
      : <span className="rounded-full bg-brand-soft px-2.5 py-1 text-xs font-semibold text-brand-dark-blue">In progress</span>}{tracker.overdue && <span className="rounded-full bg-rose-50 px-2.5 py-1 text-xs font-semibold text-rose-700">Overdue</span>}</span>
}
