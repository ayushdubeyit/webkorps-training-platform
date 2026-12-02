import { ManagedModuleTable } from '../components/ManagedModuleTable'
import { useTrainingManagementContext } from '../hooks/useTrainingManagementContext'

export function TrainingManagementLibraryPage() {
  const { modules, onDeleteModule } = useTrainingManagementContext()

  return (
    <div className="space-y-5">
      <section className="space-y-4">
        <header>
          <h2 className="text-xl font-semibold text-slate-950">Technology modules</h2>
        <p className="mt-1 text-sm text-slate-600">Select a module to edit its details, manage its status, or upload and download training PDFs.</p>
        </header>
        <ManagedModuleTable modules={modules} onDelete={onDeleteModule} />
      </section>
    </div>
  )
}
