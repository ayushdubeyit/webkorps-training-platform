import { useOutletContext } from 'react-router-dom'
import type { ManagedTrainingModule } from '../types/trainingManagement.types'

export interface TrainingManagementOutletContext {
  modules: ManagedTrainingModule[]
  onDeleteModule: (module: ManagedTrainingModule) => void
  onDocumentCountChanged: (moduleId: string, count: number) => void
  expandedProjectToolsSubcategoryId: string | null
  setExpandedProjectToolsSubcategoryId: (id: string | null) => void
}

export function useTrainingManagementContext() {
  return useOutletContext<TrainingManagementOutletContext>()
}
