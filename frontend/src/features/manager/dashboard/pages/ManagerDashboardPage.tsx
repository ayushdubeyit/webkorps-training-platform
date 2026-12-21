import { useEffect, useState } from 'react'
import { Users, UserCheck, UserRoundClock, BookOpenCheck, ArrowRight } from 'lucide-react'
import { Link } from 'react-router-dom'
import { managerApi, trainingApi } from '../../../../services/platformApi'
import { apiErrorMessage } from '../../../../services/apiError'
import type { EmployeeRecord, ManagerSummary } from '../../../../services/apiTypes'
import { ApprovalOverview } from '../components/ApprovalOverview'
import { ManagerQuickNavigation } from '../components/ManagerQuickNavigation'
import { ManagerSummaryCard } from '../components/ManagerSummaryCard'
import type { ApprovalEmployee } from '../../approvals/types/approval.types'

export function ManagerDashboardPage() {
  const [summary, setSummary] = useState<ManagerSummary | null>(null)
  const [pendingEmployees, setPendingEmployees] = useState<ApprovalEmployee[]>([])
  const [publishedModules, setPublishedModules] = useState(0)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [refreshKey, setRefreshKey] = useState(0)
  useEffect(() => {
    let active = true
    setLoading(true)
    Promise.all([managerApi.summary(), managerApi.employees({ page: 0, size: 4, status: 'PENDING' }), trainingApi.modules({ page: 0, size: 1 })])
      .then(([nextSummary, employees, modules]) => {
        if (!active) return
        setSummary(nextSummary)
        setPendingEmployees(employees.content.map(mapEmployee))
        setPublishedModules(modules.totalElements)
        setError('')
      })
      .catch((cause) => { if (active) setError(apiErrorMessage(cause)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [refreshKey])
  const now = new Date()
  const currentDate = new Intl.DateTimeFormat(undefined, { dateStyle: 'full' }).format(now)
  const dateTime = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`

  return (
    <div className="space-y-8">
      <header className="flex flex-col justify-between gap-5 sm:flex-row sm:items-end">
        <div>
          <p className="text-sm font-semibold text-brand-primary">Manager workspace</p>
          <h1 className="mt-1 text-3xl font-semibold tracking-tight text-slate-950">Welcome to your dashboard</h1>
          <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-600">
            A high-level view of employee learning and approvals.
          </p>
          <p className="mt-3 text-sm text-slate-500"><time dateTime={dateTime}>{currentDate}</time></p>
        </div>
        <Link to="/manager/approvals" className="inline-flex w-fit items-center gap-2 rounded-lg bg-brand-primary px-4 py-2.5 text-sm font-semibold text-white hover:bg-brand-primary/90 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand-primary">
          Review approvals <ArrowRight aria-hidden="true" size={17} />
        </Link>
      </header>

      {error && <p role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">{error} <button type="button" onClick={() => setRefreshKey((key) => key + 1)} className="ml-2 font-semibold underline">Retry</button></p>}

      <section aria-label="Live platform summary" className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
        <ManagerSummaryCard label="Approved employees" value={summary?.totalApprovedEmployees ?? 0} icon={Users} description={loading ? 'Loading live summary…' : 'Approved employee accounts'} />
        <ManagerSummaryCard label="Pending approvals" value={summary?.pendingApprovals ?? 0} icon={UserRoundClock} description="Employee accounts awaiting review" />
        <ManagerSummaryCard label="Published modules" value={publishedModules} icon={BookOpenCheck} description="Modules currently visible in the catalog" />
      </section>

      <div className="grid gap-6 xl:grid-cols-[1.2fr_0.8fr]">
        <ApprovalOverview pendingEmployees={pendingEmployees} />
        <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6"><div className="flex items-center gap-2"><UserCheck aria-hidden="true" size={18} className="text-brand-primary" /><h2 className="font-semibold text-slate-900">Platform activity</h2></div><p className="mt-2 text-sm leading-6 text-slate-600">No audit or recent activity endpoint is available yet.</p><Link to="/manager/training" className="mt-4 inline-flex text-sm font-semibold text-brand-primary hover:underline">Manage training modules <ArrowRight size={15} className="ml-1" /></Link></section>
      </div>

      <ManagerQuickNavigation />
    </div>
  )
}

function mapEmployee(employee: EmployeeRecord): ApprovalEmployee {
  return { id: String(employee.userId), fullName: employee.fullName, email: employee.email, employeeCode: employee.employeeCode ?? '', department: employee.department ?? '', role: employee.role, accountStatus: employee.accountStatus }
}
