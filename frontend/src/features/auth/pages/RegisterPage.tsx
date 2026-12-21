import { RegistrationForm } from '../components/RegistrationForm'
import { AuthLayout } from '../components/AuthLayout'
import { ClipboardCheck } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import axios from 'axios'
import { authApi } from '../../../services/platformApi'
import type { RegistrationData } from '../types/auth.types'

export function RegisterPage() {
  const navigate = useNavigate()
  async function register(values: RegistrationData) {
    try {
      await authApi.register({ fullName: values.fullName, email: values.email, employeeCode: values.employeeCode, department: values.department, password: values.password })
      navigate('/registration-pending', { replace: true })
    } catch (error) {
      if (axios.isAxiosError(error)) {
        const message = (error.response?.data as { message?: string } | undefined)?.message
        if (message) throw new Error(message)
        if (!error.response) throw new Error('Cannot reach the WTP server. Check that the backend is running.')
        throw new Error(`Registration failed (${error.response.status}).`)
      }
      throw error
    }
  }
  return (
    <AuthLayout formType="register">
      <section className="auth-form-card" aria-labelledby="register-title">
        <p className="auth-form-card__eyebrow">EMPLOYEE REGISTRATION</p>
        <h1 id="register-title">Create your account</h1>
        <p className="auth-form-card__intro">Register with your official details to get started.</p>
        <div className="auth-approval-note"><ClipboardCheck aria-hidden="true" size={18} /><p><strong>Manager approval required</strong><span>Your account will need manager approval before platform access is available.</span></p></div>
        <div className="auth-form-card__form auth-form-card__form--register"><RegistrationForm onSubmit={register} /></div>
      </section>
    </AuthLayout>
  )
}
