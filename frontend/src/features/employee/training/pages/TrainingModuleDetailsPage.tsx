import { useEffect, useState } from 'react'
import { ArrowLeft, BookOpen, Download, Eye } from 'lucide-react'
import { Link, useParams } from 'react-router-dom'
import { trainingApi } from '../../../../services/platformApi'
import type { TrainingFile, TrainingModule } from '../../../../services/apiTypes'
import { apiErrorMessage } from '../../../../services/apiError'

export function TrainingModuleDetailsPage() {
  const { moduleId } = useParams()
  const id = Number(moduleId)
  const [module, setModule] = useState<TrainingModule | null>(null)
  const [files, setFiles] = useState<TrainingFile[]>([])
  const [filesLoading, setFilesLoading] = useState(true)
  const [loading, setLoading] = useState(true)
  const [downloadingFileId, setDownloadingFileId] = useState<number | null>(null)
  const [previewUrl, setPreviewUrl] = useState<string | null>(null)
  const [previewFilename, setPreviewFilename] = useState('')
  const [error, setError] = useState('')
  const [filesError, setFilesError] = useState('')
  const [filesReload, setFilesReload] = useState(0)
  useEffect(() => {
    let active = true
    trainingApi.module(id).then((data) => { if (active) setModule(data) })
      .catch((cause) => { if (active) setError(apiErrorMessage(cause)) })
      .finally(() => { if (active) setLoading(false) })
    trainingApi.moduleFiles(id).then((data) => { if (active) setFiles(data) })
      .catch((cause) => { if (active) setFilesError(apiErrorMessage(cause)) })
      .finally(() => { if (active) setFilesLoading(false) })
    return () => { active = false }
  }, [id, filesReload])
  useEffect(() => () => { if (previewUrl) URL.revokeObjectURL(previewUrl) }, [previewUrl])
  async function getPdf(fileId: number) {
    if (!module) return
    setDownloadingFileId(fileId); setError('')
    try {
      return await trainingApi.downloadModuleFile(module.id, fileId)
    } catch (cause) { setError(apiErrorMessage(cause)) } finally { setDownloadingFileId(null) }
  }
  async function download(file: TrainingFile) {
    const downloaded = await getPdf(file.id)
    if (!downloaded || !module) return
    const url = URL.createObjectURL(downloaded.blob)
    const link = document.createElement('a'); link.href = url; link.download = downloaded.filename || file.originalFilename || `${module.title}.pdf`; link.click()
    window.setTimeout(() => URL.revokeObjectURL(url), 1000)
  }
  async function preview(file: TrainingFile) {
    const downloaded = await getPdf(file.id)
    if (!downloaded) return
    setPreviewUrl((previous) => {
      if (previous) URL.revokeObjectURL(previous)
      return URL.createObjectURL(downloaded.blob)
    })
    setPreviewFilename(file.originalFilename)
  }
  return <div className="space-y-7">
    <Link to="/employee/training" className="inline-flex items-center gap-2 text-sm font-semibold text-brand-primary hover:underline"><ArrowLeft size={16} /> Back to modules</Link>
    {error && <p role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">{error}</p>}
    {loading ? <p role="status">Loading module…</p> : !module ? <section className="rounded-xl border border-slate-200 bg-white p-8 text-center"><h1 className="text-xl font-semibold">Module unavailable</h1><p className="mt-2 text-sm text-slate-600">This module could not be loaded.</p></section> : <>
      <header className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8"><span className="flex size-11 items-center justify-center rounded-xl bg-brand-soft text-brand-primary"><BookOpen size={21} /></span><p className="mt-5 text-xs font-semibold uppercase tracking-wide text-brand-primary">{module.domainName ? `${module.domainName} · Published` : 'Published technology module'}</p><h1 className="mt-1 text-3xl font-semibold tracking-tight text-slate-950">{module.title}</h1><p className="mt-3 max-w-3xl whitespace-pre-line text-sm leading-6 text-slate-600">{module.description || 'No description provided.'}</p></header>
      <section className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><div><h2 className="text-lg font-semibold text-slate-900">Training PDFs</h2><p className="mt-1 text-sm leading-6 text-slate-600">{files.length} {files.length === 1 ? 'PDF is' : 'PDFs are'} available for this module.</p></div>{filesLoading ? <p role="status" className="text-sm text-slate-500">Loading uploaded PDFs…</p> : filesError ? <div role="alert" className="rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900"><p>Could not load the PDF list: {filesError}</p><button type="button" onClick={() => { setFilesLoading(true); setFilesError(''); setFilesReload((value) => value + 1) }} className="mt-2 font-semibold underline">Try again</button></div> : files.length === 0 ? <p className="rounded-lg border border-dashed border-slate-300 px-4 py-8 text-center text-sm text-slate-500">No PDFs have been uploaded for this module yet.</p> : <ul className="divide-y divide-slate-100 rounded-lg border border-slate-200">{files.map((file) => <li key={file.id} className="flex flex-col gap-3 p-4 sm:flex-row sm:items-center sm:justify-between"><div className="min-w-0"><p className="truncate text-sm font-semibold text-slate-900">{file.originalFilename}</p><p className="mt-1 text-xs text-slate-500">{file.sizeBytes.toLocaleString()} bytes{file.versionNote ? ` · ${file.versionNote}` : ''} · {new Date(file.createdAt).toLocaleDateString()}</p></div><div className="flex shrink-0 gap-2"><button type="button" disabled={downloadingFileId === file.id} onClick={() => void preview(file)} className="inline-flex items-center gap-2 rounded-lg border border-brand-primary px-3 py-2 text-xs font-semibold text-brand-primary disabled:opacity-60"><Eye size={15} />Preview</button><button type="button" disabled={downloadingFileId === file.id} onClick={() => void download(file)} className="inline-flex items-center gap-2 rounded-lg bg-brand-primary px-3 py-2 text-xs font-semibold text-white disabled:opacity-60"><Download size={15} />Download</button></div></li>)}</ul>}{previewUrl && <div><p className="mb-2 text-sm font-semibold text-slate-800">Preview: {previewFilename}</p><iframe title={`${previewFilename} preview`} src={previewUrl} className="h-[70vh] w-full rounded-lg border border-slate-200" /></div>}</section>
    </>}
  </div>
}
