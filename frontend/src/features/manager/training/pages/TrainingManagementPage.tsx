import { useEffect, useState } from 'react'
import { NavLink, Outlet, ScrollRestoration, useLocation, useNavigate } from 'react-router-dom'
import { Plus } from 'lucide-react'
import { CreateModuleDialog } from '../components/CreateModuleDialog'
import type { ManagedTrainingModule, TrainingModuleDraft } from '../types/trainingManagement.types'
import type { TrainingManagementOutletContext } from '../hooks/useTrainingManagementContext'
import { trainingApi } from '../../../../services/platformApi'
import { apiErrorMessage } from '../../../../services/apiError'

export function TrainingManagementPage() {
  const [modules, setModules] = useState<ManagedTrainingModule[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState('')
  const [isCreateOpen, setIsCreateOpen] = useState(false)
  const [expandedProjectToolsSubcategoryId, setExpandedProjectToolsSubcategoryId] = useState<string | null>(null)
  const location = useLocation()
  const navigate = useNavigate()
  const isLibrary = location.pathname === '/manager/training'

  useEffect(() => {
    let active = true
    trainingApi.managerModules({ page: 0, size: 100 })
      .then((page) => {
        if (!active) return
        setModules(page.content.map(toManagedModule))
      })
      .catch((cause) => { if (active) setError(apiErrorMessage(cause)) })
      .finally(() => { if (active) setIsLoading(false) })
    return () => { active = false }
  }, [])

  async function createModule(draft: TrainingModuleDraft) {
    try {
      const created = await trainingApi.createModule({ title: draft.name, description: draft.description })
      const module = toManagedModule(created)
      setModules((current) => [module, ...current])
      setIsCreateOpen(false)
      navigate(`/manager/training/${module.id}`)
    } catch (cause) { const message = apiErrorMessage(cause); setError(message); throw new Error(message, { cause }) }
  }

  async function deleteModule(module: ManagedTrainingModule) {
    if (!window.confirm(`Delete “${module.name}” and its uploaded PDF files? This cannot be undone.`)) return
    try {
      await trainingApi.deleteModule(Number(module.id))
      setModules((current) => current.filter((item) => item.id !== module.id))
      if (location.pathname === `/manager/training/${module.id}`) navigate('/manager/training')
    } catch (cause) { setError(apiErrorMessage(cause)) }
  }

  function updateDocumentCount(moduleId: string, count: number) {
    setModules((current) => current.map((item) => item.id === moduleId ? { ...item, documentCount: count } : item))
  }

  const outletContext: TrainingManagementOutletContext = {
    modules,
    onDeleteModule: deleteModule,
    onDocumentCountChanged: updateDocumentCount,
    expandedProjectToolsSubcategoryId,
    setExpandedProjectToolsSubcategoryId,
  }

  return (
    <div className="space-y-7">
      <ScrollRestoration />
      <header className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
          <p className="text-sm font-semibold text-brand-primary">Manager workspace</p>
          <h1 className="mt-1 text-3xl font-semibold tracking-tight text-slate-950">Training management</h1>
          <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-600">Manage technology modules and PDF training materials. Project Tools is a presentation-only feature because its backend API is not available.</p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          {isLibrary && <button type="button" onClick={() => setIsCreateOpen(true)} className="inline-flex w-fit items-center gap-2 rounded-lg bg-brand-primary px-4 py-2.5 text-sm font-semibold text-white hover:bg-brand-primary/90 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand-primary"><Plus aria-hidden="true" size={17} /> Create module</button>}
        </div>
      </header>

      <nav aria-label="Training management sections" className="flex flex-wrap gap-2 border-b border-slate-200 pb-3">
        <NavLink end to="/manager/training" className={({ isActive }) => `rounded-lg px-4 py-2 text-sm font-semibold ${isActive ? 'bg-brand-primary text-white' : 'border border-slate-300 bg-white text-slate-700 hover:bg-slate-50'}`}>Technology modules</NavLink>
        <NavLink to="/manager/training/project-tools" className={({ isActive }) => `rounded-lg px-4 py-2 text-sm font-semibold ${isActive ? 'bg-brand-primary text-white' : 'border border-slate-300 bg-white text-slate-700 hover:bg-slate-50'}`}>Project Tools</NavLink>
      </nav>

      {error && <p role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">{error}</p>}
      {isLoading && <p role="status" className="text-sm text-slate-500">Loading modules…</p>}
      <Outlet context={outletContext} />
      <CreateModuleDialog open={isCreateOpen} onClose={() => setIsCreateOpen(false)} onCreate={createModule} />
    </div>
  )
}

function toManagedModule(module: import('../../../../services/apiTypes').TrainingModule): ManagedTrainingModule {
  return { id: String(module.id), name: module.title, description: module.description ?? '', status: module.status, documentCount: module.documentCount ?? 0 }
}
