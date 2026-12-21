import type { AccountStatus, UserRole } from '../types'

export interface LoginResponse {
  accessToken: string
  tokenType: string
  userId: number
  email: string
  role: UserRole
}

export interface UserRecord {
  id: number
  fullName: string
  email: string
  role: UserRole
  accountStatus: AccountStatus
}

export interface RegistrationRequest {
  fullName: string
  email: string
  employeeCode: string
  department: string
  password: string
}

export interface RegistrationResponse {
  userId: number
  fullName: string
  email: string
  role: UserRole
  accountStatus: AccountStatus
  message: string
}

export interface EmployeeRecord {
  userId: number
  fullName: string
  email: string
  role: UserRole
  accountStatus: AccountStatus
  employeeCode: string | null
  department: string | null
  jobTitle: string | null
  createdAt: string
}

export interface PageResponse<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
  first: boolean
  last: boolean
}

export interface ManagerSummary {
  totalApprovedEmployees: number
  pendingApprovals: number
}

export interface TrainingDomain {
  id: number
  name: string
  description: string | null
  active: boolean
  createdAt: string
  updatedAt: string
}

export type TrainingModuleStatus = 'DRAFT' | 'PUBLISHED' | 'ARCHIVED'

export interface TrainingModule {
  id: number
  documentCount?: number
  domainId: number | null
  domainName: string | null
  title: string
  description: string | null
  status: TrainingModuleStatus
  createdById: number
  createdByName: string
  createdAt: string
  updatedAt: string
  publishedAt: string | null
}

export interface TrainingFile {
  id: number
  originalFilename: string
  mimeType: string
  sizeBytes: number
  versionNote: string | null
  uploadedById: number
  uploadedByName: string
  createdAt: string
}

export type EnrollmentStatus = 'IN_PROGRESS' | 'COMPLETED' | 'PAUSED'
export type TrainingWorkStatus = 'BENCH' | 'DEPLOYED'

export interface TrainingEnrollment {
  id: number
  employeeId: number
  employeeName: string
  employeeEmail: string
  employeeCode: string | null
  department: string | null
  jobTitle: string | null
  moduleId: number
  moduleName: string
  startDate: string
  targetEndDate: string
  status: EnrollmentStatus
  workStatus: TrainingWorkStatus | null
  dailyUpdateCount: number
  lastUpdateDate: string | null
  missingDailyUpdate: boolean
  overdue: boolean
  createdAt: string
  updatedAt: string
}

export interface TrackerRemark {
  id: number
  managerId: number
  managerName: string
  remark: string
  createdAt: string
}

export interface TrainingDailyLog {
  id: number
  logDate: string
  dayNumber: number
  topicsCovered: string
  learningSummary: string
  hoursWorked: number
  workStatus: TrainingWorkStatus | null
  blockers: string | null
  submittedAt: string
  updatedAt: string
  editable: boolean
  remarks: TrackerRemark[]
}

export interface ProjectToolVideo {
  id: number
  toolId: string
  type: 'VIDEO'
  title: string
  description: string | null
  fileName: string
  mimeType: string
  version: string
  fileSizeBytes: number
  uploadedAt: string
  fileReference: string
}

export interface ProjectToolDocument {
  id: number
  toolId: string
  type: 'DOCUMENT'
  title: string
  description: string | null
  fileName: string
  mimeType: string
  version: string
  fileSizeBytes: number
  uploadedAt: string
  fileReference: string
}

export type TaskStatus = 'TODO' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED'
export type TaskPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT'

export interface TaskRemark {
  id: number
  employeeId: number
  employeeName: string
  remark: string
  createdAt: string
}

export interface TaskAssignee {
  employeeId: number
  employeeName: string
  employeeEmail: string
  status: TaskStatus
  assignedAt: string
  remarks: TaskRemark[]
}

export interface Task {
  id: number
  title: string
  description: string | null
  priority: TaskPriority
  dueDate: string
  createdById: number
  createdByName: string
  createdAt: string
  updatedAt: string
  assignments: TaskAssignee[]
}

export interface UsPulseCity {
  id: number
  cityKey: string
  displayName: string
  latitude: number
  longitude: number
  timeZone: string
  currentTime: string
  indiaTime: string
}

export type UsPulseCategory = 'CORPORATE' | 'TECHNOLOGY' | 'WEATHER' | 'EMERGENCIES' | 'TIME_ZONES' | 'CORPORATE_CULTURE' | 'QUIZZES'
export interface UsPulseItem {
  id: number
  category: UsPulseCategory
  headline: string
  summary: string
  relatedCompany: string | null
  sourceName: string
  sourceUrl: string
  externalKey: string
  cityId: number | null
  cityName: string | null
  severity: string | null
  issuedAt: string | null
  expiresAt: string | null
  publishedAt: string | null
  retrievedAt: string
  detailsJson: string | null
  bookmarked: boolean
  stale: boolean
}
export interface UsPulseQuizOption { id: number; optionText: string }
export interface UsPulseQuizQuestion {
  id: number
  category: string
  difficulty: string
  questionText: string
  options: UsPulseQuizOption[]
}
export interface UsPulseQuizResult {
  attemptId: number
  questionId: number
  correct: boolean
  scorePercentage: number
  correctAnswers: number
  totalQuestions: number
  explanation: string
  correctOptionIds: number[]
  attemptedAt: string
}
export interface UsPulseQuizAttemptHistory {
  attemptId: number
  questionId: number
  category: string
  questionText: string
  correct: boolean
  selectedOptionIds: number[]
  attemptedAt: string
}
