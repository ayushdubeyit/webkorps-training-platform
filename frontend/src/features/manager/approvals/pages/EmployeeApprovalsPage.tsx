import { useEffect, useMemo, useState } from 'react'
import { ApprovalConfirmationDialog } from '../components/ApprovalConfirmationDialog'
import { ApprovalFilters } from '../components/ApprovalFilters'
import { ApprovalStats } from '../components/ApprovalStats'
import { ApprovalTable } from '../components/ApprovalTable'
import { EmployeeDetailsPanel } from '../components/EmployeeDetailsPanel'
import { managerApi } from '../../../../services/platformApi'
import { apiErrorMessage } from '../../../../services/apiError'
import type {
  ApprovalAction,
  ApprovalEmployee,
  ApprovalStatusFilter,
} from '../types/approval.types'

export function EmployeeApprovalsPage() {
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState<ApprovalStatusFilter>('ALL')
  const [selectedEmployee, setSelectedEmployee] = useState<ApprovalEmployee | null>(null)
  const [confirmation, setConfirmation] = useState<{
    employee: ApprovalEmployee
    action: ApprovalAction
  } | null>(null)
  const [notice, setNotice] = useState('')
  const [employees, setEmployees] = useState<ApprovalEmployee[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)

  useEffect(() => {
    let active = true
    setIsLoading(true)
    setError('')
    managerApi.employees({ page: 0, size: 100, search: search.trim() || undefined, status: status === 'ALL' ? undefined : status })
      .then((page) => { if (active) setEmployees(page.content.map((employee) => ({
        id: String(employee.userId), fullName: employee.fullName, email: employee.email,
        employeeCode: employee.employeeCode ?? '', department: employee.department ?? '',
        role: employee.role, accountStatus: employee.accountStatus,
      }))) })
      .catch((cause) => { if (active) setError(apiErrorMessage(cause)) })
      .finally(() => { if (active) setIsLoading(false) })
    return () => { active = false }
  }, [search, status, refreshKey])

  const filteredEmployees = useMemo(() => {
    const normalizedSearch = search.trim().toLocaleLowerCase()
    return employees.filter((employee) => {
      const matchesStatus = status === 'ALL' || employee.accountStatus === status
      const matchesSearch = !normalizedSearch || [
        employee.fullName,
        employee.email,
        employee.employeeCode,
        employee.department,
      ].some((value) => value.toLocaleLowerCase().includes(normalizedSearch))
      return matchesStatus && matchesSearch
    })
  }, [employees, search, status])

  function openConfirmation(employee: ApprovalEmployee, action: ApprovalAction) {
    setNotice('')
    setConfirmation({ employee, action })
  }

  async function confirmAction() {
    if (!confirmation) return
    try {
      const action = confirmation.action === 'approve' ? managerApi.approveEmployee : managerApi.rejectEmployee
      await action(Number(confirmation.employee.id))
      setNotice(`${confirmation.employee.fullName}'s account was ${confirmation.action === 'approve' ? 'approved' : 'rejected'}.`)
      setConfirmation(null)
      setRefreshKey((key) => key + 1)
    } catch (cause) { setError(apiErrorMessage(cause)) }
  }

  return (
    <div className="space-y-7">
      <header>
        <p className="text-sm font-semibold text-brand-primary">Manager workspace</p>
        <h1 className="mt-1 text-3xl font-semibold tracking-tight text-slate-950">Employee Approvals</h1>
        <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-600">
          Review employee account requests and their current approval status.
        </p>
      </header>

      {notice && <p role="status" aria-live="polite" className="rounded-lg border border-slate-200 bg-white px-4 py-3 text-sm text-slate-800">{notice}</p>}
      {error && <p role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">{error} <button type="button" onClick={() => setRefreshKey((key) => key + 1)} className="ml-2 font-semibold underline">Retry</button></p>}

      <ApprovalStats employees={employees} />

      <section className="space-y-4" aria-label="Employee records">
        <ApprovalFilters
          search={search}
          status={status}
          onSearchChange={setSearch}
          onStatusChange={setStatus}
        />
        <p className="text-xs text-slate-500" aria-live="polite">{isLoading ? 'Loading employee records…' : `Showing ${filteredEmployees.length} matching employee${filteredEmployees.length === 1 ? '' : 's'}`}</p>
        {!isLoading && <ApprovalTable
          employees={filteredEmployees}
          onSelect={setSelectedEmployee}
          onAction={openConfirmation}
        />}
      </section>

      <EmployeeDetailsPanel employee={selectedEmployee} onClose={() => setSelectedEmployee(null)} />
      <ApprovalConfirmationDialog
        employee={confirmation?.employee ?? null}
        action={confirmation?.action ?? null}
        onCancel={() => setConfirmation(null)}
        onConfirm={confirmAction}
      />
    </div>
  )
}
