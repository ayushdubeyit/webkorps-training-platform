import type { TrainingDocument } from '../../../training/types/training.types'
import type { TrainingModuleStatus } from '../../../../services/apiTypes'

export interface ManagedTrainingModule {
  id: string
  name: string
  description: string
  status: TrainingModuleStatus
  documentCount: number
}

export interface TrainingModuleDraft {
  name: string
  description: string
}

export interface TrainingDocumentDraft {
  title: string
  description: string
  version: string
  file: File
}

export type ManagedTrainingDocument = TrainingDocument
