import { BookOpen, Trash2, ExternalLink } from 'lucide-react'
import { Link } from 'react-router-dom'
import type { ManagedTrainingModule } from '../types/trainingManagement.types'

interface ManagedModuleTableProps {
  modules: ManagedTrainingModule[]
  onDelete: (module: ManagedTrainingModule) => void
}

export function ManagedModuleTable({ modules, onDelete }: ManagedModuleTableProps) {
  return (
    <section aria-labelledby="managed-modules-heading" className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
      <header className="border-b border-slate-100 px-5 py-4">
        <h2 id="managed-modules-heading" className="font-semibold text-slate-900">Technology modules</h2>
        <p className="mt-1 text-sm text-slate-500">{modules.length} modules</p>
      </header>
      {modules.length === 0 ? (
        <p className="px-5 py-10 text-center text-sm text-slate-500">No technology modules have been created yet.</p>
      ) : (
        <ul className="divide-y divide-slate-100">
          {modules.map((module) => (
            <li key={module.id}>
              <div className="flex items-center gap-3 border-l-4 border-transparent px-5 py-4 transition hover:border-brand-primary hover:bg-blue-50/70">
                <Link to={`/manager/training/${module.id}`} className="flex min-w-0 flex-1 items-center gap-3 text-left focus-visible:outline-2 focus-visible:outline-inset focus-visible:outline-brand-primary">
                <span className="flex size-10 shrink-0 items-center justify-center rounded-lg bg-brand-soft text-brand-primary"><BookOpen aria-hidden="true" size={18} /></span>
                <span className="min-w-0 flex-1">
                  <span className="block truncate text-sm font-semibold text-slate-900">{module.name}</span>
                  <span className="mt-0.5 block truncate text-xs font-medium text-slate-600">{module.status} · {module.documentCount} {module.documentCount === 1 ? 'document' : 'documents'}</span>
                </span>
                <span className="inline-flex shrink-0 items-center gap-1.5 rounded-md bg-brand-primary px-3 py-2 text-xs font-semibold text-white">Open module <ExternalLink aria-hidden="true" size={14} /></span>
                </Link>
                <button type="button" onClick={() => onDelete(module)} aria-label={`Delete ${module.name}`} title={`Delete ${module.name}`} className="rounded-md p-2 text-red-700 hover:bg-red-50 focus-visible:outline-2 focus-visible:outline-red-700"><Trash2 size={17} /></button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
