import { useEffect, useRef, useState, type FormEvent } from 'react'
import { isAxiosError } from 'axios'
import { AlertTriangle, ArrowLeft, Download, FileUp, Files, Trash2, X } from 'lucide-react'
import { Link, useParams } from 'react-router-dom'
import { trainingApi } from '../../../../services/platformApi'
import type { TrainingFile, TrainingModule } from '../../../../services/apiTypes'
import { apiErrorMessage } from '../../../../services/apiError'
import { WebkorpsLoader } from '../../../../components/ui/WebkorpsLoader'
import { useTrainingManagementContext } from '../hooks/useTrainingManagementContext'

export function TrainingModuleManagementPage() {
  const { onDocumentCountChanged } = useTrainingManagementContext()
  const { moduleId } = useParams()
  const id = Number(moduleId)
  const invalidModuleId = !Number.isSafeInteger(id) || id <= 0
  const [module, setModule] = useState<TrainingModule | null>(null)
  const [title, setTitle] = useState('')
  const [description, setDescription] = useState('')
  const [versionNote, setVersionNote] = useState('')
  const [files, setFiles] = useState<TrainingFile[]>([])
  const [filesLoading, setFilesLoading] = useState(true)
  const [downloadingFileId, setDownloadingFileId] = useState<number | null>(null)
  const [filePendingDeletion, setFilePendingDeletion] = useState<TrainingFile | null>(null)
  const [deletingFileId, setDeletingFileId] = useState<number | null>(null)
  const fileInputRef = useRef<HTMLInputElement>(null)
  const deleteDialogRef = useRef<HTMLDialogElement>(null)
  const duplicateDialogRef = useRef<HTMLDialogElement>(null)
  const [progress, setProgress] = useState(0)
  const [busy, setBusy] = useState(false)
  const [uploading, setUploading] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [duplicateFileName, setDuplicateFileName] = useState('')

  useEffect(() => {
    const dialog = deleteDialogRef.current
    if (!dialog) return
    if (filePendingDeletion && !dialog.open) dialog.showModal()
    if (!filePendingDeletion && dialog.open) dialog.close()
  }, [filePendingDeletion])

  useEffect(() => {
    const dialog = duplicateDialogRef.current
    if (!dialog) return
    if (duplicateFileName && !dialog.open) dialog.showModal()
    if (!duplicateFileName && dialog.open) dialog.close()
  }, [duplicateFileName])

  useEffect(() => {
    let active = true
    if (invalidModuleId) return
    trainingApi.module(id).then((data) => {
      if (!active) return
      setModule(data)
      setTitle(data.title)
      setDescription(data.description ?? '')
    }).catch((cause) => { if (active) setError(apiErrorMessage(cause)) })
    trainingApi.moduleFiles(id).then((data) => {
      if (!active) return
      setFiles(data)
      setModule((current) => current ? { ...current, documentCount: data.length } : current)
    }).catch((cause) => { if (active) setError(apiErrorMessage(cause)) })
      .finally(() => { if (active) setFilesLoading(false) })
    return () => { active = false }
  }, [id, invalidModuleId])

  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!module) return
    setBusy(true); setError(''); setNotice('')
    try {
      const updated = await trainingApi.updateModule(module.id, {
        title: title.trim(),
        description: description.trim(),
      })
      setModule(updated)
      setTitle(updated.title)
      setDescription(updated.description ?? '')
      setNotice('Module details saved.')
    } catch (cause) { setError(apiErrorMessage(cause)) } finally { setBusy(false) }
  }

  async function changeStatus(action: 'publish' | 'archive') {
    if (!module) return
    setBusy(true); setError(''); setNotice('')
    try {
      const updated = action === 'publish' ? await trainingApi.publishModule(module.id) : await trainingApi.archiveModule(module.id)
      setModule(updated); setNotice(action === 'publish' ? 'Module published.' : 'Module archived.')
    } catch (cause) { setError(apiErrorMessage(cause)) } finally { setBusy(false) }
  }

  async function upload(file: File) {
    if (!module) return
    if (file.type !== 'application/pdf' || !file.name.toLowerCase().endsWith('.pdf')) { setError('Choose a PDF file with a .pdf extension and application/pdf MIME type.'); return }
    if (file.size > 10 * 1024 * 1024) { setError('PDF must be 10 MB or smaller.'); return }
    setBusy(true); setUploading(true); setProgress(0); setError(''); setNotice('')
    try {
      const uploaded = await trainingApi.uploadPdf(module.id, file, versionNote, setProgress)
      const documentCount = files.length + 1
      setFiles((current) => [uploaded, ...current])
      setModule((current) => current ? { ...current, documentCount } : current)
      onDocumentCountChanged(String(module.id), documentCount)
      setNotice(`${uploaded.originalFilename} uploaded and added to the module.`)
      setVersionNote('')
    } catch (cause) {
      const responseError = isAxiosError(cause)
        ? cause.response?.data as { error?: string } | undefined
        : undefined
      if (isAxiosError(cause) && cause.response?.status === 409 && responseError?.error === 'Duplicate File') {
        setDuplicateFileName(file.name)
      } else {
        setError(apiErrorMessage(cause))
      }
    } finally {
      setBusy(false)
      setUploading(false)
      if (fileInputRef.current) fileInputRef.current.value = ''
    }
  }

  async function download(file: TrainingFile) {
    if (!module) return
    setDownloadingFileId(file.id); setError('')
    try {
      const downloaded = await trainingApi.downloadModuleFile(module.id, file.id)
      saveBlob(downloaded.blob, downloaded.filename || file.originalFilename)
    } catch (cause) { setError(apiErrorMessage(cause)) } finally { setDownloadingFileId(null) }
  }

  async function deletePdf() {
    if (!module || !filePendingDeletion) return
    const file = filePendingDeletion
    setBusy(true); setDeletingFileId(file.id); setError(''); setNotice('')
    try {
      await trainingApi.deleteModuleFile(module.id, file.id)
      const nextFiles = files.filter((current) => current.id !== file.id)
      setFiles(nextFiles)
      setModule((current) => current ? { ...current, documentCount: nextFiles.length } : current)
      onDocumentCountChanged(String(module.id), nextFiles.length)
      setNotice(`${file.originalFilename} was deleted and is no longer available to employees.`)
      setFilePendingDeletion(null)
    } catch (cause) {
      setError(apiErrorMessage(cause))
    } finally {
      setBusy(false)
      setDeletingFileId(null)
    }
  }

  const hasUnsavedChanges = Boolean(module && (title.trim() !== module.title || description.trim() !== (module.description ?? '')))

  return <>
  <div className="mx-auto max-w-4xl space-y-6">
    <Link to="/manager/training" className="inline-flex items-center gap-2 text-sm font-semibold text-brand-primary hover:underline"><ArrowLeft size={16} /> Back to training modules</Link>
    {(error || invalidModuleId) && <p role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800">{error || 'Invalid module ID.'}</p>}
    {notice && <p role="status" className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">{notice}</p>}
    {!module ? !error && !invalidModuleId && <p role="status">Loading module…</p> : !invalidModuleId && <>
      <header className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><p className="text-xs font-semibold uppercase tracking-wide text-brand-primary">Technology module · {module.status}</p><h1 className="mt-2 text-2xl font-semibold text-slate-950">{module.title}</h1><p className="mt-2 text-sm text-slate-600">{module.description || 'No description provided.'}</p></header>
      <form onSubmit={save} className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><h2 className="font-semibold text-slate-900">Edit module</h2><label className="block text-sm font-medium text-slate-700">Title<input name="title" value={title} onChange={(event) => setTitle(event.target.value)} maxLength={200} required className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2.5" /></label><label className="block text-sm font-medium text-slate-700">Description<textarea name="description" value={description} onChange={(event) => setDescription(event.target.value)} maxLength={5000} rows={3} className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2.5" /></label><div className="flex flex-wrap gap-2">{hasUnsavedChanges && <button disabled={busy || module.status === 'ARCHIVED'} className="rounded-lg bg-brand-primary px-4 py-2.5 text-sm font-semibold text-white disabled:opacity-50">Save changes</button>}{module.status === 'DRAFT' && <button type="button" disabled={busy} onClick={() => changeStatus('publish')} className="rounded-lg border border-emerald-600 px-4 py-2.5 text-sm font-semibold text-emerald-800 disabled:opacity-50">Publish</button>}{module.status !== 'ARCHIVED' && <button type="button" disabled={busy} onClick={() => changeStatus('archive')} className="rounded-lg border border-slate-300 px-4 py-2.5 text-sm font-semibold text-slate-700 disabled:opacity-50">Archive</button>}</div></form>
      <section className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm"><div className="flex flex-wrap items-start justify-between gap-2"><div><h2 className="font-semibold text-slate-900">Training PDFs</h2><p className="mt-1 text-sm text-slate-600">Upload multiple PDFs to this technology module. Employees can view and download every uploaded file.</p></div><span className="rounded-full bg-blue-100 px-3 py-1 text-xs font-bold text-blue-900">{files.length} {files.length === 1 ? 'document' : 'documents'}</span></div><input ref={fileInputRef} type="file" accept=".pdf,application/pdf" aria-label="Choose a training PDF" onChange={(event) => { const selected = event.currentTarget.files?.[0]; if (selected) void upload(selected) }} className="sr-only"/><button type="button" onClick={() => fileInputRef.current?.click()} disabled={busy || module.status === 'ARCHIVED'} className="inline-flex items-center gap-2 rounded-md bg-brand-primary px-3 py-2 text-sm font-semibold text-white disabled:opacity-50"><FileUp size={15} /> Upload PDF</button>{filesLoading ? <p role="status" className="text-sm text-slate-500">Loading uploaded PDFs…</p> : files.length === 0 ? <p className="rounded-lg border border-dashed border-slate-300 px-4 py-8 text-center text-sm text-slate-500">No PDFs uploaded for this module yet.</p> : <ul className="divide-y divide-slate-100 rounded-lg border border-slate-200">{files.map((file) => <li key={file.id} className="flex flex-col gap-3 p-4 sm:flex-row sm:items-center sm:justify-between"><div className="min-w-0"><p className="truncate text-sm font-semibold text-slate-900">{file.originalFilename}</p><p className="mt-1 text-xs text-slate-500">{file.sizeBytes.toLocaleString()} bytes{file.versionNote ? ` · ${file.versionNote}` : ''} · {new Date(file.createdAt).toLocaleString()}</p></div><div className="flex w-fit items-center gap-1"><button type="button" onClick={() => void download(file)} disabled={busy || downloadingFileId === file.id} className="inline-flex items-center gap-2 rounded-md border border-slate-300 px-3 py-2 text-xs font-semibold text-slate-700 disabled:opacity-50"><Download size={14} />{downloadingFileId === file.id ? 'Downloading…' : 'Download'}</button><button type="button" onClick={() => setFilePendingDeletion(file)} disabled={busy || deletingFileId === file.id} aria-label={`Delete ${file.originalFilename}`} title={`Delete ${file.originalFilename}`} className="rounded-md p-2 text-red-700 hover:bg-red-50 focus-visible:outline-2 focus-visible:outline-red-700 disabled:opacity-50"><Trash2 aria-hidden="true" size={16} /></button></div></li>)}</ul>}<label className="block max-w-lg text-xs font-medium text-slate-600">Version note (optional)<input value={versionNote} onChange={(event) => setVersionNote(event.target.value)} maxLength={500} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-normal" /></label></section>
    </>}
  </div>
  <dialog ref={duplicateDialogRef} onClose={() => setDuplicateFileName('')} aria-labelledby="duplicate-pdf-title" aria-describedby="duplicate-pdf-description" className="m-auto w-[calc(100%-2rem)] max-w-md rounded-2xl border border-slate-200 bg-white p-0 text-slate-900 shadow-2xl backdrop:bg-slate-950/40">
    {duplicateFileName && <div className="p-6 sm:p-7">
      <div className="flex items-start justify-between gap-4">
        <span className="flex size-11 shrink-0 items-center justify-center rounded-xl bg-amber-50 text-amber-700"><Files aria-hidden="true" size={22} /></span>
        <button type="button" onClick={() => duplicateDialogRef.current?.close()} aria-label="Close duplicate file notice" className="rounded-md p-2 text-slate-500 hover:bg-slate-100 focus-visible:outline-2 focus-visible:outline-brand-primary"><X aria-hidden="true" size={18} /></button>
      </div>
      <h2 id="duplicate-pdf-title" className="mt-4 text-lg font-semibold text-slate-950">PDF already uploaded</h2>
      <p id="duplicate-pdf-description" className="mt-2 text-sm leading-6 text-slate-600"><span className="font-semibold text-slate-800">{duplicateFileName}</span> has the same contents as a PDF already in this technology module. Each PDF can only be added once.</p>
      <p className="mt-2 text-sm leading-6 text-slate-600">Choose a different PDF, or delete the existing document from the list before uploading it again.</p>
      <div className="mt-6 flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
        <button type="button" onClick={() => duplicateDialogRef.current?.close()} className="rounded-lg border border-slate-300 px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50 focus-visible:outline-2 focus-visible:outline-brand-primary">Close</button>
        <button type="button" onClick={() => { duplicateDialogRef.current?.close(); fileInputRef.current?.click() }} className="rounded-lg bg-brand-primary px-4 py-2.5 text-sm font-semibold text-white hover:bg-brand-primary/90 focus-visible:outline-2 focus-visible:outline-brand-primary">Choose another PDF</button>
      </div>
    </div>}
  </dialog>
  <dialog ref={deleteDialogRef} onClose={() => setFilePendingDeletion(null)} aria-labelledby="training-pdf-delete-title" className="m-auto w-[calc(100%-2rem)] max-w-md rounded-2xl border border-slate-200 bg-white p-0 text-slate-900 shadow-2xl backdrop:bg-slate-950/40">
    {filePendingDeletion && <div className="p-6"><span className="flex size-10 items-center justify-center rounded-full bg-red-50 text-red-700"><AlertTriangle aria-hidden="true" size={20} /></span><h2 id="training-pdf-delete-title" className="mt-4 text-lg font-semibold">Delete {filePendingDeletion.originalFilename}?</h2><p className="mt-2 text-sm leading-6 text-slate-600">Employees will no longer be able to view or download this PDF. This action cannot be undone.</p>{error && <p role="alert" className="mt-4 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-800">{error}</p>}<div className="mt-6 flex flex-col-reverse gap-2 sm:flex-row sm:justify-end"><button type="button" disabled={busy} onClick={() => deleteDialogRef.current?.close()} className="rounded-lg border border-slate-300 px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50">Cancel</button><button type="button" disabled={busy} onClick={() => void deletePdf()} className="inline-flex items-center justify-center gap-2 rounded-lg bg-red-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-red-800 disabled:opacity-50">{deletingFileId === filePendingDeletion.id ? 'Deleting…' : 'Delete PDF'}</button></div></div>}
  </dialog>
  {uploading && <div role="dialog" aria-modal="true" aria-labelledby="pdf-upload-progress-title" className="fixed inset-0 z-[100] flex items-center justify-center bg-slate-950/55 p-4"><div className="w-full max-w-sm rounded-2xl bg-white p-8 text-center shadow-2xl"><WebkorpsLoader size={72} label="Uploading PDF" /><h2 id="pdf-upload-progress-title" className="mt-5 text-lg font-semibold text-slate-950">Uploading training PDF</h2><p role="status" className="mt-2 text-sm text-slate-600">{progress > 0 ? `${progress}% uploaded. Please keep this page open.` : 'Preparing secure upload…'}</p><div role="progressbar" aria-label="PDF upload progress" aria-valuemin={0} aria-valuemax={100} aria-valuenow={progress} className="mt-5 h-2 overflow-hidden rounded-full bg-slate-100"><div className="h-full rounded-full bg-brand-primary transition-all" style={{ width: `${progress}%` }} /></div></div></div>}
  </>
}

function saveBlob(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url; link.download = filename; link.click()
  URL.revokeObjectURL(url)
}
