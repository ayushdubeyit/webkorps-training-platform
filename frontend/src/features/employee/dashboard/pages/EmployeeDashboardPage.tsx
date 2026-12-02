import { useEffect, useState } from 'react'
import { BookOpenCheck, CircleCheck, ListTodo, PlayCircle, Wrench } from 'lucide-react'
import { Link } from 'react-router-dom'
import { ManagerSummaryCard } from '../../../manager/dashboard/components/ManagerSummaryCard'
import { EmployeeQuickNavigation } from '../components/EmployeeQuickNavigation'
import { useAuth } from '../../../auth/AuthProvider'
import { taskApi, trainingApi } from '../../../../services/platformApi'
import type { Task, TrainingModule } from '../../../../services/apiTypes'
import { apiErrorMessage } from '../../../../services/apiError'

export function EmployeeDashboardPage() {
  const { user } = useAuth()
  const [tasks, setTasks] = useState<Task[]>([])
  const [modules, setModules] = useState<TrainingModule[]>([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  useEffect(() => {
    let active = true
    Promise.all([taskApi.employeeTasks({ page: 0, size: 100 }), trainingApi.modules({ page: 0, size: 100 })])
      .then(([taskPage, modulePage]) => { if (active) { setTasks(taskPage.content); setModules(modulePage.content) } })
      .catch((cause) => { if (active) setError(apiErrorMessage(cause)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])
  const assignments = tasks.flatMap((task) => task.assignments.map((assignment) => ({ task, assignment })))
  const completedTasks = assignments.filter(({ assignment }) => assignment.status === 'COMPLETED').length
  const activeTasks = assignments.filter(({ assignment }) => assignment.status !== 'COMPLETED').length
  const today = new Date().toISOString().slice(0, 10)
  return <div className="space-y-8"><header><p className="text-sm font-semibold text-brand-primary">Employee workspace</p><h1 className="mt-1 text-3xl font-semibold tracking-tight">Welcome, {user?.email.split('@')[0]}</h1><p className="mt-2 text-sm text-slate-600">Your live task assignments and published training modules.</p><p className="mt-3 text-sm text-slate-500"><time dateTime={today}>{new Intl.DateTimeFormat(undefined, { dateStyle: 'full' }).format(new Date())}</time></p></header>{error && <p role="alert" className="rounded-lg bg-red-50 p-4 text-sm text-red-800">{error}</p>}<section aria-label="Live employee summary" className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4"><ManagerSummaryCard label="Published modules" value={modules.length} icon={BookOpenCheck} description={loading ? 'Loading…' : 'Available in the catalog'} /><ManagerSummaryCard label="Completed tasks" value={completedTasks} icon={CircleCheck} description="Your completed assignments" /><ManagerSummaryCard label="Open tasks" value={activeTasks} icon={ListTodo} description="Assignments still in progress" /><ManagerSummaryCard label="In-progress tasks" value={assignments.filter(({ assignment }) => assignment.status === 'IN_PROGRESS').length} icon={PlayCircle} description="Tasks you have started" /></section><section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><div className="flex flex-wrap items-center justify-between gap-2"><div><h2 className="font-semibold">Recent assignments</h2><p className="mt-1 text-sm text-slate-500">Tasks assigned to your account</p></div><Link to="/employee/my-tasks" className="text-sm font-semibold text-brand-primary hover:underline">View all tasks</Link></div>{assignments.length ? <ul className="mt-4 divide-y divide-slate-100">{assignments.slice(0, 5).map(({ task, assignment }) => <li key={`${task.id}-${assignment.employeeId}`} className="py-3"><p className="font-medium">{task.title}</p><p className="mt-1 text-sm text-slate-500">Due {task.dueDate} · {assignment.status.replace('_', ' ').toLowerCase()}</p></li>)}</ul> : <p className="mt-4 text-sm text-slate-600">{loading ? 'Loading assignments…' : 'No tasks assigned yet.'}</p>}</section><section className="rounded-xl border border-brand-secondary/40 bg-brand-soft p-5"><h2 className="font-semibold text-slate-900">Training progress</h2><p className="mt-2 text-sm leading-6 text-slate-700">The backend provides published modules and PDF downloads, but it does not track enrollment or completion progress yet.</p><Link to="/employee/training" className="mt-3 inline-flex text-sm font-semibold text-brand-primary hover:underline">Browse training catalog</Link></section><section aria-labelledby="employee-project-tools-heading" className="flex flex-col gap-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm sm:flex-row sm:items-center sm:justify-between"><div className="flex items-start gap-3"><span className="flex size-10 shrink-0 items-center justify-center rounded-lg bg-brand-soft text-brand-primary"><Wrench aria-hidden="true" size={20} /></span><div><h2 id="employee-project-tools-heading" className="font-semibold text-slate-900">Project Tools</h2><p className="mt-1 text-sm leading-6 text-slate-600">Browse tools and learning resources. Some Project Tools content is preview-only.</p></div></div><Link to="/employee/training/project-tools" className="inline-flex w-fit items-center rounded-lg bg-brand-primary px-4 py-2.5 text-sm font-semibold text-white hover:bg-brand-primary/90 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand-primary">Browse Project Tools</Link></section><EmployeeQuickNavigation /></div>
}
