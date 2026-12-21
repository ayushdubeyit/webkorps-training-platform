import { useEffect, useState } from 'react'
import { ArrowLeft, CalendarDays, ListTodo, MessageSquareText } from 'lucide-react'
import { Link } from 'react-router-dom'
import { taskApi } from '../../../../services/platformApi'
import type { Task, TaskStatus } from '../../../../services/apiTypes'
import { apiErrorMessage } from '../../../../services/apiError'

export function EmployeeMyTasksPage() {
  const [tasks, setTasks] = useState<Task[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [remarkDrafts, setRemarkDrafts] = useState<Record<number, string>>({})
  const [busyTask, setBusyTask] = useState<number | null>(null)
  const [refreshKey, setRefreshKey] = useState(0)
  useEffect(() => {
    let active = true
    setLoading(true); setError('')
    taskApi.employeeTasks({ page: 0, size: 100 })
      .then((page) => { if (active) setTasks(page.content) })
      .catch((cause) => { if (active) setError(apiErrorMessage(cause)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [refreshKey])
  async function updateStatus(taskId: number, status: TaskStatus) {
    setBusyTask(taskId); setError('')
    try { const updated = await taskApi.updateStatus(taskId, status); setTasks((current) => current.map((task) => task.id === taskId ? updated : task)) }
    catch (cause) { setError(apiErrorMessage(cause)) } finally { setBusyTask(null) }
  }
  async function addRemark(taskId: number) {
    const remark = remarkDrafts[taskId]?.trim()
    if (!remark) return
    setBusyTask(taskId); setError('')
    try { await taskApi.addRemark(taskId, remark); setRemarkDrafts((current) => ({ ...current, [taskId]: '' })); setRefreshKey((key) => key + 1) }
    catch (cause) { setError(apiErrorMessage(cause)) } finally { setBusyTask(null) }
  }
  return <div className="space-y-7"><nav aria-label="Breadcrumb" className="flex items-center gap-2 text-sm text-slate-500"><Link to="/employee" className="hover:text-brand-primary hover:underline">Employee workspace</Link><span aria-hidden="true">/</span><span aria-current="page" className="font-medium text-slate-800">My Tasks</span></nav><header><p className="text-sm font-semibold text-brand-primary">Employee workspace</p><h1 className="mt-1 text-3xl font-semibold tracking-tight">My Tasks</h1><p className="mt-2 text-sm text-slate-600">Assignments from your manager.</p></header>{error && <p role="alert" className="rounded-lg bg-red-50 p-4 text-sm text-red-800">{error} <button type="button" onClick={() => setRefreshKey((key) => key + 1)} className="font-semibold underline">Retry</button></p>}{loading ? <p role="status">Loading tasks…</p> : tasks.length ? <ul className="space-y-4">{tasks.map((task) => { const assignment = task.assignments[0]; if (!assignment) return null; return <li key={task.id} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6"><div className="flex flex-wrap justify-between gap-3"><div><h2 className="text-lg font-semibold">{task.title}</h2><p className="mt-2 whitespace-pre-line text-sm leading-6 text-slate-600">{task.description || 'No description provided.'}</p></div><span className="h-fit rounded-full bg-brand-soft px-3 py-1 text-xs font-semibold text-brand-dark-blue">{assignment.status.replace('_', ' ')}</span></div><p className="mt-4 flex items-center gap-2 text-sm text-slate-600"><CalendarDays size={15} /> Due {task.dueDate} · {task.priority}</p>{assignment.remarks.length > 0 && <div className="mt-4 space-y-2 border-t border-slate-100 pt-4"><h3 className="text-sm font-semibold">Remarks</h3>{assignment.remarks.map((remark) => <p key={remark.id} className="rounded-lg bg-slate-50 p-3 text-sm text-slate-700"><span className="font-medium">{remark.employeeName}</span>: {remark.remark}</p>)}</div>}<div className="mt-4 flex flex-wrap gap-2 border-t border-slate-100 pt-4">{assignment.status === 'TODO' && <button type="button" disabled={busyTask === task.id} onClick={() => updateStatus(task.id, 'IN_PROGRESS')} className="rounded-lg bg-brand-primary px-4 py-2 text-sm font-semibold text-white disabled:opacity-50"><ListTodo size={15} className="mr-1 inline" />Start task</button>}{assignment.status === 'IN_PROGRESS' && <button type="button" disabled={busyTask === task.id} onClick={() => updateStatus(task.id, 'COMPLETED')} className="rounded-lg bg-emerald-700 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50">Mark completed</button>}{assignment.status !== 'COMPLETED' && <><label className="sr-only" htmlFor={`remark-${task.id}`}>Add a remark</label><input id={`remark-${task.id}`} value={remarkDrafts[task.id] ?? ''} onChange={(event) => setRemarkDrafts((current) => ({ ...current, [task.id]: event.target.value }))} maxLength={2000} placeholder="Add a remark" className="min-w-48 flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm"/><button type="button" disabled={busyTask === task.id || !remarkDrafts[task.id]?.trim()} onClick={() => addRemark(task.id)} className="inline-flex items-center gap-1 rounded-lg border border-slate-300 px-3 py-2 text-sm font-semibold disabled:opacity-50"><MessageSquareText size={15} /> Add remark</button></>}</div></li> })}</ul> : <section className="rounded-2xl border border-dashed border-slate-300 bg-white px-6 py-14 text-center"><ListTodo size={24} className="mx-auto text-brand-primary" /><h2 className="mt-4 text-lg font-semibold">No tasks assigned yet</h2><p className="mt-2 text-sm text-slate-600">New assignments will appear here.</p><Link to="/employee" className="mt-5 inline-flex items-center gap-2 text-sm font-semibold text-brand-primary"><ArrowLeft size={15} />Back to dashboard</Link></section>}</div>
}
