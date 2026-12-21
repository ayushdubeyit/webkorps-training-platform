import { useEffect, useState, type FormEvent } from 'react'
import { ArrowLeft, ClipboardList } from 'lucide-react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { managerApi, taskApi } from '../../../../services/platformApi'
import type { EmployeeRecord, TaskPriority } from '../../../../services/apiTypes'
import { apiErrorMessage } from '../../../../services/apiError'

export function AssignEmployeeTaskPage() {
  const { employeeId } = useParams()
  const id = Number(employeeId)
  const navigate = useNavigate()
  const [employee, setEmployee] = useState<EmployeeRecord | null>(null)
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  useEffect(() => {
    let active = true
    managerApi.employee(id).then((data) => { if (active) setEmployee(data) })
      .catch((cause) => { if (active) setError(apiErrorMessage(cause)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [id])
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const title = String(form.get('title') ?? '').trim()
    const description = String(form.get('description') ?? '').trim()
    const priority = String(form.get('priority') ?? 'MEDIUM') as TaskPriority
    const dueDate = String(form.get('dueDate') ?? '')
    if (!employee) return
    setBusy(true); setError('')
    let createdTaskId: number | null = null
    try {
      const created = await taskApi.create({ title, description, priority, dueDate })
      createdTaskId = created.id
      await taskApi.assign(created.id, [employee.userId])
      navigate(`/manager/employees/${employee.userId}`, { replace: true })
    } catch (cause) {
      const reason = apiErrorMessage(cause)
      setError(createdTaskId === null
        ? reason
        : `Task ${createdTaskId} was created, but assignment to ${employee.fullName} failed. It remains unassigned. ${reason} You can review it in Task Management.`)
    } finally { setBusy(false) }
  }
  if (loading) return <p role="status">Loading employee…</p>
  if (!employee) return <p role="alert" className="rounded-lg bg-red-50 p-4 text-sm text-red-800">{error || 'Employee not found.'}</p>
  return <div className="mx-auto max-w-3xl space-y-6"><Link to={`/manager/employees/${id}`} className="inline-flex items-center gap-2 text-sm font-semibold text-brand-primary"><ArrowLeft size={16} /> Back to {employee.fullName}</Link><header><p className="text-sm font-semibold text-brand-primary">Manager workspace</p><h1 className="mt-1 text-3xl font-semibold">Assign a task</h1><p className="mt-2 text-sm text-slate-600">Create a task and assign it to {employee.fullName}.</p></header>{error && <p role="alert" className="rounded-lg bg-red-50 p-4 text-sm text-red-800">{error}</p>}<form onSubmit={submit} className="space-y-5 rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><div className="flex items-center gap-2 text-sm font-semibold"><ClipboardList size={18} className="text-brand-primary" /> Task details</div><label className="block text-sm font-medium">Title<input name="title" required maxLength={200} className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2.5" /></label><label className="block text-sm font-medium">Description<textarea name="description" maxLength={5000} rows={4} className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2.5" /></label><div className="grid gap-4 sm:grid-cols-2"><label className="block text-sm font-medium">Priority<select name="priority" className="mt-1.5 w-full rounded-lg border border-slate-300 bg-white px-3 py-2.5">{(['LOW', 'MEDIUM', 'HIGH', 'URGENT'] satisfies TaskPriority[]).map((value) => <option key={value}>{value}</option>)}</select></label><label className="block text-sm font-medium">Due date<input name="dueDate" type="date" required className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2.5" /></label></div><p className="text-xs leading-5 text-slate-500">Backend tasks support a title, description, priority, due date, assignment, status, and remarks. Start date, separate instructions, and reference links are not part of the current API.</p><div className="flex justify-end"><button disabled={busy} className="rounded-lg bg-brand-primary px-5 py-2.5 text-sm font-semibold text-white disabled:opacity-60">{busy ? 'Creating…' : 'Create and assign'}</button></div></form></div>
}
