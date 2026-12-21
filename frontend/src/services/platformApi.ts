import axios from 'axios'
import { apiClient } from './apiClient'
import type {
  EmployeeRecord,
  LoginResponse,
  ManagerSummary,
  PageResponse,
  ProjectToolDocument,
  ProjectToolVideo,
  RegistrationRequest,
  RegistrationResponse,
  Task,
  TaskPriority,
  TaskStatus,
  TrainingDomain,
  TrainingFile,
  TrainingModule,
  TrainingEnrollment,
  TrainingDailyLog,
  TrackerRemark,
  UserRecord,
  UsPulseCity,
  UsPulseItem,
  UsPulseQuizQuestion,
  UsPulseQuizResult,
  UsPulseQuizAttemptHistory,
} from './apiTypes'

export const authApi = {
  login: async (email: string, password: string) => (await apiClient.post<LoginResponse>('/auth/login', { email, password })).data,
  register: async (request: RegistrationRequest) => (await apiClient.post<RegistrationResponse>('/auth/register', request)).data,
}

export const managerApi = {
  summary: async () => (await apiClient.get<ManagerSummary>('/manager/dashboard/summary')).data,
  employees: async (params: { page?: number; size?: number; search?: string; status?: string } = {}) =>
    (await apiClient.get<PageResponse<EmployeeRecord>>('/manager/employees', { params })).data,
  employee: async (id: number) => (await apiClient.get<EmployeeRecord>(`/manager/employees/${id}`)).data,
  approveEmployee: async (id: number) => (await apiClient.patch(`/manager/employees/${id}/approve`)).data,
  rejectEmployee: async (id: number) => (await apiClient.patch(`/manager/employees/${id}/reject`)).data,
}

export const userApi = {
  get: async (id: number) => (await apiClient.get<UserRecord>(`/users/${id}`)).data,
}

export const trainingApi = {
  createDomain: async (request: { name: string; description?: string }) => (await apiClient.post<TrainingDomain>('/manager/domains', request)).data,
  updateDomain: async (id: number, request: { name?: string; description?: string }) => (await apiClient.patch<TrainingDomain>(`/manager/domains/${id}`, request)).data,
  deactivateDomain: async (id: number) => (await apiClient.patch<TrainingDomain>(`/manager/domains/${id}/deactivate`)).data,
  modules: async (params: { page?: number; size?: number; domainId?: number; search?: string } = {}) =>
    (await apiClient.get<PageResponse<TrainingModule>>('/modules', { params })).data,
  managerModules: async (params: { page?: number; size?: number } = {}) =>
    (await apiClient.get<PageResponse<TrainingModule>>('/manager/modules', { params })).data,
  module: async (id: number) => (await apiClient.get<TrainingModule>(`/modules/${id}`)).data,
  moduleFiles: async (id: number) => (await apiClient.get<TrainingFile[]>(`/modules/${id}/files`)).data,
  deleteModuleFile: async (id: number, fileId: number) => {
    await apiClient.delete(`/manager/modules/${id}/files/${fileId}`)
  },
  createModule: async (request: { domainId?: number | null; title: string; description?: string }) => (await apiClient.post<TrainingModule>('/manager/modules', request)).data,
  updateModule: async (id: number, request: { domainId?: number | null; title?: string; description?: string }) => (await apiClient.patch<TrainingModule>(`/manager/modules/${id}`, request)).data,
  publishModule: async (id: number) => (await apiClient.patch<TrainingModule>(`/manager/modules/${id}/publish`)).data,
  archiveModule: async (id: number) => (await apiClient.patch<TrainingModule>(`/manager/modules/${id}/archive`)).data,
  deleteModule: async (id: number) => { await apiClient.delete(`/manager/modules/${id}`) },
  uploadPdf: async (id: number, file: File, versionNote: string, onUploadProgress?: (percent: number) => void) => {
    const body = new FormData()
    body.append('file', file)
    if (versionNote.trim()) body.append('versionNote', versionNote.trim())
    return (await apiClient.post<TrainingFile>(`/manager/modules/${id}/files`, body, {
      onUploadProgress: (event) => event.total && onUploadProgress?.(Math.round((event.loaded * 100) / event.total)),
    })).data
  },
  downloadPdf: async (id: number) => {
    let response
    try {
      response = await apiClient.get<Blob>(`/modules/${id}/download`, { responseType: 'blob' })
    } catch (error) {
      if (axios.isAxiosError(error) && error.response?.status === 404) {
        throw new Error('No PDF has been uploaded for this module yet.', { cause: error })
      }
      throw error
    }
    const disposition = response.headers['content-disposition'] as string | undefined
    const encodedFilename = disposition?.match(/filename\*=UTF-8''([^;]+)/i)?.[1]
    const plainFilename = disposition?.match(/filename="?([^";]+)"?/i)?.[1]
    let filename = plainFilename
    if (encodedFilename) {
      try { filename = decodeURIComponent(encodedFilename) } catch { filename = encodedFilename }
    }
    return { blob: response.data, filename }
  },
  downloadModuleFile: async (id: number, fileId: number) => {
    const response = await apiClient.get<Blob>(`/modules/${id}/files/${fileId}/download`, { responseType: 'blob' })
    const disposition = response.headers['content-disposition'] as string | undefined
    const encodedFilename = disposition?.match(/filename\*=UTF-8''([^;]+)/i)?.[1]
    const plainFilename = disposition?.match(/filename="?([^";]+)"?/i)?.[1]
    let filename = plainFilename
    if (encodedFilename) {
      try { filename = decodeURIComponent(encodedFilename) } catch { filename = encodedFilename }
    }
    return { blob: response.data, filename }
  },
}

export const taskApi = {
  employeeTasks: async (params: { page?: number; size?: number; status?: TaskStatus; priority?: TaskPriority; search?: string } = {}) =>
    (await apiClient.get<PageResponse<Task>>('/tasks', { params })).data,
  employeeTask: async (id: number) => (await apiClient.get<Task>(`/tasks/${id}`)).data,
  updateStatus: async (id: number, status: TaskStatus) => (await apiClient.patch<Task>(`/tasks/${id}/status`, { status })).data,
  addRemark: async (id: number, remark: string) => (await apiClient.post(`/tasks/${id}/remarks`, { remark })).data,
  managerTasks: async (params: { page?: number; size?: number; employeeId?: number; status?: TaskStatus; priority?: TaskPriority; search?: string } = {}) =>
    (await apiClient.get<PageResponse<Task>>('/manager/tasks', { params })).data,
  create: async (request: { title: string; description?: string; priority: TaskPriority; dueDate: string }) =>
    (await apiClient.post<Task>('/manager/tasks', request)).data,
  update: async (id: number, request: { title?: string; description?: string; priority?: TaskPriority; dueDate?: string }) =>
    (await apiClient.patch<Task>(`/manager/tasks/${id}`, request)).data,
  assign: async (id: number, employeeIds: number[]) =>
    (await apiClient.post<Task>(`/manager/tasks/${id}/assign`, { employeeIds })).data,
}

export const trainingTrackerApi = {
  start: async (moduleId: number, request: { startDate: string; targetEndDate: string }) =>
    (await apiClient.post<TrainingEnrollment>(`/modules/${moduleId}/enrollments`, request)).data,
  myEnrollments: async () => (await apiClient.get<TrainingEnrollment[]>('/employee/enrollments')).data,
  myEnrollment: async (id: number) => (await apiClient.get<TrainingEnrollment>(`/employee/enrollments/${id}`)).data,
  myLogs: async (id: number) => (await apiClient.get<TrainingDailyLog[]>(`/employee/enrollments/${id}/logs`)).data,
  createLog: async (id: number, request: Omit<TrainingDailyLog, 'id' | 'logDate' | 'dayNumber' | 'submittedAt' | 'updatedAt' | 'editable' | 'remarks'>) =>
    (await apiClient.post<TrainingDailyLog>(`/employee/enrollments/${id}/logs`, request)).data,
  updateLog: async (enrollmentId: number, logId: number, request: Omit<TrainingDailyLog, 'id' | 'logDate' | 'dayNumber' | 'submittedAt' | 'updatedAt' | 'editable' | 'remarks'>) =>
    (await apiClient.put<TrainingDailyLog>(`/employee/enrollments/${enrollmentId}/logs/${logId}`, request)).data,
  complete: async (id: number) => (await apiClient.patch<TrainingEnrollment>(`/employee/enrollments/${id}/complete`)).data,
  managerEnrollments: async (params: { page?: number; size?: number; employeeId?: number; moduleId?: number; status?: string; fromDate?: string; toDate?: string } = {}) =>
    (await apiClient.get<PageResponse<TrainingEnrollment>>('/manager/training/enrollments', { params })).data,
  managerEnrollment: async (id: number) => (await apiClient.get<TrainingEnrollment>(`/manager/training/enrollments/${id}`)).data,
  managerLogs: async (id: number) => (await apiClient.get<TrainingDailyLog[]>(`/manager/training/enrollments/${id}/logs`)).data,
  addRemark: async (logId: number, remark: string) =>
    (await apiClient.post<TrackerRemark>(`/manager/training/logs/${logId}/remarks`, { remark })).data,
}

export const projectToolsApi = {
  videos: async (toolId: string) =>
    (await apiClient.get<ProjectToolVideo[]>(`/project-tools/${encodeURIComponent(toolId)}/videos`)).data,
  documents: async (toolId: string) =>
    (await apiClient.get<ProjectToolDocument[]>(`/project-tools/${encodeURIComponent(toolId)}/documents`)).data,
  uploadVideo: async (toolId: string, file: File, title: string, description: string, onUploadProgress?: (percent: number) => void) => {
    const body = new FormData()
    body.append('file', file)
    body.append('title', title)
    if (description.trim()) body.append('description', description.trim())
    return (await apiClient.post<ProjectToolVideo>(`/manager/project-tools/${encodeURIComponent(toolId)}/videos`, body, {
      onUploadProgress: (event) => event.total && onUploadProgress?.(Math.round((event.loaded * 100) / event.total)),
    })).data
  },
  replaceVideo: async (toolId: string, videoId: number, file: File, title: string, description: string, onUploadProgress?: (percent: number) => void) => {
    const body = new FormData()
    body.append('file', file)
    body.append('title', title)
    if (description.trim()) body.append('description', description.trim())
    return (await apiClient.put<ProjectToolVideo>(`/manager/project-tools/${encodeURIComponent(toolId)}/videos/${videoId}`, body, {
      onUploadProgress: (event) => event.total && onUploadProgress?.(Math.round((event.loaded * 100) / event.total)),
    })).data
  },
  uploadDocument: async (toolId: string, file: File, title: string, description: string, version: string, onUploadProgress?: (percent: number) => void) => {
    const body = new FormData()
    body.append('file', file)
    body.append('title', title)
    body.append('version', version)
    if (description.trim()) body.append('description', description.trim())
    return (await apiClient.post<ProjectToolDocument>(`/manager/project-tools/${encodeURIComponent(toolId)}/documents`, body, {
      onUploadProgress: (event) => event.total && onUploadProgress?.(Math.round((event.loaded * 100) / event.total)),
    })).data
  },
  replaceDocument: async (toolId: string, documentId: number, file: File, title: string, description: string, version: string, onUploadProgress?: (percent: number) => void) => {
    const body = new FormData()
    body.append('file', file)
    body.append('title', title)
    body.append('version', version)
    if (description.trim()) body.append('description', description.trim())
    return (await apiClient.put<ProjectToolDocument>(`/manager/project-tools/${encodeURIComponent(toolId)}/documents/${documentId}`, body, {
      onUploadProgress: (event) => event.total && onUploadProgress?.(Math.round((event.loaded * 100) / event.total)),
    })).data
  },
  deleteVideo: async (toolId: string, videoId: number) => {
    await apiClient.delete(`/manager/project-tools/${encodeURIComponent(toolId)}/videos/${videoId}`)
  },
  deleteDocument: async (toolId: string, documentId: number) => {
    await apiClient.delete(`/manager/project-tools/${encodeURIComponent(toolId)}/documents/${documentId}`)
  },
}

export const usPulseApi = {
  cities: async () => (await apiClient.get<UsPulseCity[]>('/us-pulse/cities')).data,
  feed: async (params: { category?: string; cityId?: number; bookmarked?: boolean; page?: number; size?: number } = {}, signal?: AbortSignal) =>
    (await apiClient.get<PageResponse<UsPulseItem>>('/us-pulse/feed', { params, signal })).data,
  bookmark: async (id: number) => { await apiClient.post(`/us-pulse/bookmarks/${id}`) },
  removeBookmark: async (id: number) => { await apiClient.delete(`/us-pulse/bookmarks/${id}`) },
  dailyQuiz: async () => (await apiClient.get<UsPulseQuizQuestion>('/us-pulse/quizzes/daily')).data,
  quizzes: async (params: { category?: string; page?: number; size?: number } = {}) =>
    (await apiClient.get<PageResponse<UsPulseQuizQuestion>>('/us-pulse/quizzes', { params })).data,
  attemptQuiz: async (questionId: number, optionIds: number[]) =>
    (await apiClient.post<UsPulseQuizResult>(`/us-pulse/quizzes/${questionId}/attempts`, { optionIds })).data,
  quizHistory: async (params: { page?: number; size?: number } = {}) =>
    (await apiClient.get<PageResponse<UsPulseQuizAttemptHistory>>('/us-pulse/quizzes/attempts', { params })).data,
}
