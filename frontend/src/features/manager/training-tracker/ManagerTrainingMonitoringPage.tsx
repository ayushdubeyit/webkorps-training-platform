import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { ChartNoAxesColumnIncreasing, RefreshCw } from 'lucide-react'
import { managerApi, trainingApi, trainingTrackerApi } from '../../../services/platformApi'
import type { EmployeeRecord, PageResponse, TrainingEnrollment, TrainingModule } from '../../../services/apiTypes'
import { apiErrorMessage } from '../../../services/apiError'
import { TrackerBadge, WorkStatusBadge } from '../../employee/tracker/EmployeeTrackerPage'

export function ManagerTrainingMonitoringPage() {
  const [employees, setEmployees] = useState<EmployeeRecord[]>([])
  const [modules, setModules] = useState<TrainingModule[]>([])
  const [data, setData] = useState<PageResponse<TrainingEnrollment> | null>(null)
  const [employeeId, setEmployeeId] = useState('')
  const [moduleId, setModuleId] = useState('')
  const [status, setStatus] = useState('')
  const [fromDate, setFromDate] = useState('')
  const [toDate, setToDate] = useState('')
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refresh, setRefresh] = useState(0)

  useEffect(() => {
    managerApi.employees({ page: 0, size: 100 }).then((result) => setEmployees(result.content)).catch(() => setEmployees([]))
    trainingApi.managerModules({ page: 0, size: 100 }).then((result) => setModules(result.content)).catch(() => setModules([]))
  }, [])

  useEffect(() => {
    let active = true
    async function fetchEnrollments() {
      setLoading(true); setError('')
      try {
        const result = await trainingTrackerApi.managerEnrollments({ page, size: 20, employeeId: employeeId ? Number(employeeId) : undefined, moduleId: moduleId ? Number(moduleId) : undefined, status: status || undefined, fromDate: fromDate || undefined, toDate: toDate || undefined })
        if (active) setData(result)
      } catch (cause) { if (active) setError(apiErrorMessage(cause)) }
      finally { if (active) setLoading(false) }
    }
    void fetchEnrollments()
    const interval = window.setInterval(() => { void fetchEnrollments() }, 30_000)
    return () => { active = false; window.clearInterval(interval) }
  }, [employeeId, fromDate, moduleId, page, refresh, status, toDate])

  function changeFilter(setter: (value: string) => void, value: string) { setPage(0); setter(value) }
  return <div className="mx-auto max-w-7xl space-y-6">
    <header className="flex flex-wrap items-end justify-between gap-3"><div><p className="text-sm font-semibold text-brand-primary">Manager workspace</p><h1 className="mt-1 text-3xl font-semibold tracking-tight">Training Monitoring</h1><p className="mt-2 text-sm text-slate-600">Monitor employee learning activity and review daily progress. The list refreshes every 30 seconds.</p></div><button type="button" onClick={() => setRefresh((n) => n + 1)} className="inline-flex items-center gap-2 rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm font-semibold"><RefreshCw size={15} /> Refresh</button></header>
    {error && <p role="alert" className="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-800">{error}</p>}
    <section className="grid gap-3 rounded-xl border border-slate-200 bg-white p-4 sm:grid-cols-2 lg:grid-cols-5"><label className="text-xs font-semibold text-slate-600">Employee<select value={employeeId} onChange={(e) => changeFilter(setEmployeeId, e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"><option value="">All employees</option>{employees.map((employee) => <option key={employee.userId} value={employee.userId}>{employee.fullName}</option>)}</select></label><label className="text-xs font-semibold text-slate-600">Training module<select value={moduleId} onChange={(e) => changeFilter(setModuleId, e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"><option value="">All modules</option>{modules.map((module) => <option key={module.id} value={module.id}>{module.title}</option>)}</select></label><label className="text-xs font-semibold text-slate-600">Enrollment status<select value={status} onChange={(e) => changeFilter(setStatus, e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"><option value="">All statuses</option>{['IN_PROGRESS', 'COMPLETED', 'PAUSED'].map((value) => <option key={value}>{value}</option>)}</select></label><label className="text-xs font-semibold text-slate-600">Started from<input type="date" value={fromDate} onChange={(e) => changeFilter(setFromDate, e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" /></label><label className="text-xs font-semibold text-slate-600">Started through<input type="date" value={toDate} onChange={(e) => changeFilter(setToDate, e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" /></label></section>
    {loading && !data ? <p role="status" className="rounded-xl bg-white p-8 text-center text-sm text-slate-500">Loading training activity…</p> : data?.content.length ? <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm"><table className="min-w-[1180px] w-full text-left text-sm"><thead className="bg-slate-50 text-xs text-slate-600"><tr>{['Employee', 'Profile', 'Training module', 'Started', 'Expected completion', 'Work status', 'Daily updates', 'Last update', 'Today’s update', 'Status', ''].map((heading, index) => <th key={`${heading}-${index}`} className="border-b border-slate-200 px-4 py-3 font-semibold">{heading}</th>)}</tr></thead><tbody className="divide-y divide-slate-100">{data.content.map((item) => <tr key={item.id} className="text-slate-700"><td className="px-4 py-3"><p className="font-semibold text-slate-900">{item.employeeName}</p><p className="text-xs text-slate-500">{item.employeeEmail}</p></td><td className="px-4 py-3 text-xs">{[item.employeeCode, item.department, item.jobTitle].filter(Boolean).join(' · ') || '—'}</td><td className="px-4 py-3 font-medium">{item.moduleName}</td><td className="px-4 py-3">{item.startDate}</td><td className="px-4 py-3">{item.targetEndDate}</td><td className="px-4 py-3"><WorkStatusBadge status={item.workStatus} /></td><td className="px-4 py-3">{item.dailyUpdateCount}</td><td className="px-4 py-3">{item.lastUpdateDate ?? '—'}</td><td className="px-4 py-3">{item.status === 'IN_PROGRESS' ? item.missingDailyUpdate ? <span className="font-semibold text-amber-700">No update today</span> : <span className="text-emerald-700">Updated today</span> : '—'}</td><td className="px-4 py-3"><TrackerBadge tracker={item} /></td><td className="px-4 py-3"><Link to={`/manager/training-monitoring/${item.id}`} className="whitespace-nowrap text-xs font-semibold text-brand-primary hover:underline">View tracker</Link></td></tr>)}</tbody></table></div> : <div className="rounded-xl border border-dashed border-slate-300 bg-white p-12 text-center"><ChartNoAxesColumnIncreasing className="mx-auto text-brand-primary" /><h2 className="mt-3 font-semibold">No enrollments found</h2><p className="mt-1 text-sm text-slate-500">New employee starts and daily updates appear here automatically.</p></div>}
    <div className="flex justify-end gap-3"><button disabled={!data || data.first || loading} onClick={() => setPage((n) => Math.max(0, n - 1))} className="rounded-lg border px-3 py-2 text-sm disabled:opacity-50">Previous</button><span className="py-2 text-sm text-slate-500">Page {(data?.number ?? page) + 1} of {Math.max(data?.totalPages ?? 0, 1)}</span><button disabled={!data || data.last || loading} onClick={() => setPage((n) => n + 1)} className="rounded-lg border px-3 py-2 text-sm disabled:opacity-50">Next</button></div>
  </div>
}
