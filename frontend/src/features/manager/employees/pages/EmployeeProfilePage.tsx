import { useEffect, useState } from 'react'
import { ArrowLeft, ClipboardList, UserRound } from 'lucide-react'
import { Link, useParams } from 'react-router-dom'
import { managerApi, taskApi } from '../../../../services/platformApi'
import type { EmployeeRecord, Task } from '../../../../services/apiTypes'
import { apiErrorMessage } from '../../../../services/apiError'

export function EmployeeProfilePage() {
  const { employeeId } = useParams()
  const id = Number(employeeId)
  const [employee, setEmployee] = useState<EmployeeRecord | null>(null)
  const [tasks, setTasks] = useState<Task[]>([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  useEffect(() => {
    let active = true
    Promise.all([managerApi.employee(id), taskApi.managerTasks({ employeeId: id, page: 0, size: 100 })])
      .then(([record, page]) => { if (active) { setEmployee(record); setTasks(page.content) } })
      .catch((cause) => { if (active) setError(apiErrorMessage(cause)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [id])
  if (loading) return <p role="status">Loading employee…</p>
  if (!employee) return <div className="space-y-5"><Link to="/manager/employees" className="inline-flex items-center gap-2 text-sm font-semibold text-brand-primary"><ArrowLeft size={16} /> Employees</Link><p role="alert" className="rounded-lg bg-red-50 p-4 text-sm text-red-800">{error || 'Employee not found.'}</p></div>
  return <div className="mx-auto max-w-5xl space-y-7">
    <Link to="/manager/employees" className="inline-flex items-center gap-2 text-sm font-semibold text-brand-primary hover:underline"><ArrowLeft size={16} /> Back to employees</Link>
    {error && <p role="alert" className="rounded-lg bg-red-50 p-4 text-sm text-red-800">{error}</p>}
    <header className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"><div className="flex items-center gap-4"><span className="flex size-14 items-center justify-center rounded-xl bg-brand-soft text-brand-primary"><UserRound size={25} /></span><div><h1 className="text-2xl font-semibold">{employee.fullName}</h1><p className="mt-1 text-sm text-slate-500">{employee.email}</p></div></div><Link to={`/manager/employees/${employee.userId}/assign-task`} className="rounded-lg bg-brand-primary px-4 py-2.5 text-sm font-semibold text-white">Assign task</Link></header>
    <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><h2 className="font-semibold">Employee details</h2><dl className="mt-4 grid gap-4 sm:grid-cols-2"><Datum label="Employee code" value={employee.employeeCode} /><Datum label="Department" value={employee.department} /><Datum label="Job title" value={employee.jobTitle} /><Datum label="Account status" value={employee.accountStatus} /></dl></section>
    <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><h2 className="flex items-center gap-2 font-semibold"><ClipboardList size={18} /> Assigned tasks ({tasks.reduce((count, task) => count + task.assignments.filter((item) => item.employeeId === id).length, 0)})</h2>{tasks.length ? <ul className="mt-4 divide-y divide-slate-100">{tasks.map((task) => { const assignment = task.assignments.find((item) => item.employeeId === id); return assignment && <li key={task.id} className="py-3"><p className="font-medium">{task.title}</p><p className="mt-1 text-sm text-slate-600">Due {task.dueDate} · {assignment.status.replace('_', ' ').toLowerCase()}</p></li> })}</ul> : <p className="mt-3 text-sm text-slate-600">No tasks assigned to this employee.</p>}</section>
  </div>
}
function Datum({ label, value }: { label: string; value: string | null }) { return <div><dt className="text-xs uppercase text-slate-500">{label}</dt><dd className="mt-1 text-sm font-medium text-slate-800">{value || 'Not provided'}</dd></div> }
