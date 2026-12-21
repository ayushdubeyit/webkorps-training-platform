import { useEffect, useMemo, useState } from 'react'
import { ArrowRight, BookOpen } from 'lucide-react'
import { Link } from 'react-router-dom'
import { TrainingSearch } from '../components/TrainingSearch'
import { trainingApi } from '../../../../services/platformApi'
import type { TrainingModule } from '../../../../services/apiTypes'
import { apiErrorMessage } from '../../../../services/apiError'

export function TrainingModulesPage() {
  const [search, setSearch] = useState('')
  const [modules, setModules] = useState<TrainingModule[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  useEffect(() => {
    let active = true
    trainingApi.modules({ page: 0, size: 100, search: search.trim() || undefined })
      .then((page) => { if (active) setModules(page.content) })
      .catch((cause) => { if (active) setError(apiErrorMessage(cause)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [search])
  const visibleModules = useMemo(() => modules.filter((module) => `${module.title} ${module.domainName ?? ''} ${module.description ?? ''}`.toLowerCase().includes(search.trim().toLowerCase())), [modules, search])
  return <div className="space-y-7">
    <header><p className="text-sm font-semibold text-brand-primary">Employee workspace</p><h1 className="mt-1 text-3xl font-semibold tracking-tight text-slate-950">Training modules</h1><p className="mt-2 max-w-2xl text-sm leading-6 text-slate-600">Browse published training modules and download their latest PDF reference.</p></header>
    {error && <p role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">{error}</p>}
    <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between"><TrainingSearch value={search} onChange={setSearch} /><p className="text-sm text-slate-500" aria-live="polite">{loading ? 'Loading catalog…' : `${visibleModules.length} published modules`}</p></div>
    {!loading && !error && visibleModules.length === 0 ? <div role="status" className="rounded-xl border border-dashed border-slate-300 bg-white px-6 py-14 text-center"><h2 className="font-semibold text-slate-900">No modules available</h2><p className="mt-1 text-sm text-slate-500">Published training modules will appear here when available.</p></div> : !error && <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">{visibleModules.map((module) => <article key={module.id} className="flex h-full flex-col rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><span className="flex size-11 items-center justify-center rounded-xl bg-brand-soft text-brand-primary"><BookOpen size={21} /></span><p className="mt-5 text-xs font-semibold uppercase tracking-wide text-brand-primary">{module.domainName ?? 'Technology module'}</p><h2 className="mt-1 text-lg font-semibold text-slate-950">{module.title}</h2><p className="mt-2 flex-1 text-sm leading-6 text-slate-600">{module.description || 'No description provided.'}</p><Link to={`/employee/training/${module.id}`} className="mt-5 inline-flex items-center gap-1.5 border-t border-slate-100 pt-4 text-sm font-semibold text-brand-primary hover:underline">Open module <ArrowRight size={16} /></Link></article>)}</div>}
  </div>
}
