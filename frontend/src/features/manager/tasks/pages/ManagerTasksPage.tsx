import { useEffect, useState, type FormEvent } from 'react'
import { ClipboardList } from 'lucide-react'
import { taskApi } from '../../../../services/platformApi'
import type { Task, TaskPriority, TaskStatus } from '../../../../services/apiTypes'
import { apiErrorMessage } from '../../../../services/apiError'

export function ManagerTasksPage() {
  const [tasks, setTasks] = useState<Task[]>([])
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('')
  const [priority, setPriority] = useState('')
  const [page, setPage] = useState(0)
  const [pages, setPages] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refresh, setRefresh] = useState(0)
  useEffect(() => {
    let active = true
    setLoading(true); setError('')
    taskApi.managerTasks({ page, size: 20, search: search.trim() || undefined, status: (status || undefined) as TaskStatus | undefined, priority: (priority || undefined) as TaskPriority | undefined })
      .then((result) => { if (active) { setTasks(result.content); setPages(result.totalPages) } })
      .catch((cause) => { if (active) setError(apiErrorMessage(cause)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [page, priority, refresh, search, status])
  async function update(event: FormEvent<HTMLFormElement>, task: Task) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setError('')
    try {
      await taskApi.update(task.id, { title: String(form.get('title')), description: String(form.get('description')), dueDate: String(form.get('dueDate')), priority: String(form.get('priority')) as TaskPriority })
      setRefresh((value) => value + 1)
    } catch (cause) { setError(apiErrorMessage(cause)) }
  }
  return <div className="mx-auto max-w-7xl space-y-6"><header><p className="text-sm font-semibold text-brand-primary">Manager workspace</p><h1 className="mt-1 text-3xl font-semibold">Task management</h1><p className="mt-2 text-sm text-slate-600">Review tasks, filter assignments, and edit task details.</p></header>{error && <p role="alert" className="rounded-lg bg-red-50 p-4 text-sm text-red-800">{error} <button type="button" onClick={() => setRefresh((value) => value + 1)} className="font-semibold underline">Retry</button></p>}<section className="grid gap-3 rounded-xl border border-slate-200 bg-white p-4 sm:grid-cols-3"><label className="text-sm">Search<input value={search} onChange={(event) => { setPage(0); setSearch(event.target.value) }} placeholder="Task title or description" className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2" /></label><label className="text-sm">Status<select value={status} onChange={(event) => { setPage(0); setStatus(event.target.value) }} className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2"><option value="">All statuses</option>{['TODO', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'].map((value) => <option key={value}>{value}</option>)}</select></label><label className="text-sm">Priority<select value={priority} onChange={(event) => { setPage(0); setPriority(event.target.value) }} className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2"><option value="">All priorities</option>{['LOW', 'MEDIUM', 'HIGH', 'URGENT'].map((value) => <option key={value}>{value}</option>)}</select></label></section>{loading ? <p role="status">Loading tasks…</p> : tasks.length ? <ul className="space-y-4">{tasks.map((task) => <li key={task.id} className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><div className="flex flex-wrap justify-between gap-3"><div><h2 className="font-semibold">{task.title}</h2><p className="mt-1 text-sm text-slate-600">{task.description || 'No description'} · {task.priority} · Due {task.dueDate}</p><p className="mt-2 text-xs text-slate-500">Assigned to {task.assignments.map((person) => `${person.employeeName} (${person.status})`).join(', ') || 'No employees'}</p></div><span className="text-xs text-slate-500">Created by {task.createdByName}</span></div><details className="mt-4 border-t border-slate-100 pt-3"><summary className="cursor-pointer text-sm font-semibold text-brand-primary">Edit task</summary><form onSubmit={(event) => update(event, task)} className="mt-4 grid gap-3 sm:grid-cols-2"><label className="text-sm">Title<input name="title" defaultValue={task.title} required maxLength={200} className="mt-1 w-full rounded border px-3 py-2" /></label><label className="text-sm">Due date<input name="dueDate" type="date" defaultValue={task.dueDate} required className="mt-1 w-full rounded border px-3 py-2" /></label><label className="text-sm">Priority<select name="priority" defaultValue={task.priority} className="mt-1 w-full rounded border bg-white px-3 py-2">{['LOW', 'MEDIUM', 'HIGH', 'URGENT'].map((value) => <option key={value}>{value}</option>)}</select></label><label className="text-sm">Description<textarea name="description" defaultValue={task.description ?? ''} maxLength={5000} rows={2} className="mt-1 w-full rounded border px-3 py-2" /></label><button className="w-fit rounded-lg bg-brand-primary px-4 py-2 text-sm font-semibold text-white">Save changes</button></form></details></li>)}</ul> : <div className="rounded-xl border border-dashed border-slate-300 bg-white px-6 py-12 text-center"><ClipboardList className="mx-auto text-brand-primary" /><p className="mt-3 text-sm text-slate-600">No tasks match the selected filters.</p></div>}<div className="flex justify-end gap-2"><button disabled={page === 0 || loading} onClick={() => setPage((value) => value - 1)} className="rounded border px-3 py-2 text-sm disabled:opacity-50">Previous</button><span className="px-2 py-2 text-sm text-slate-500">Page {page + 1} of {Math.max(pages, 1)}</span><button disabled={page + 1 >= pages || loading} onClick={() => setPage((value) => value + 1)} className="rounded border px-3 py-2 text-sm disabled:opacity-50">Next</button></div></div>
}
