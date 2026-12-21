import { Link, useLocation, useNavigate } from 'react-router-dom'
import { LoginForm } from '../components/LoginForm'
import { AuthLayout } from '../components/AuthLayout'
import { useAuth } from '../AuthProvider'
import axios from 'axios'

export function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  async function submit(credentials: { email: string; password: string }) {
    try {
      const response = await login(credentials.email, credentials.password)
      const from = (location.state as { from?: { pathname?: string } } | null)?.from?.pathname
      const home = response.role === 'MANAGER' ? '/manager' : '/employee'
      navigate(from?.startsWith(home) ? from : home, { replace: true })
    } catch (error) {
      if (axios.isAxiosError(error)) {
        const message = (error.response?.data as { message?: string } | undefined)?.message
        if (error.response?.status === 401) throw new Error('The email or password is incorrect.')
        if (message) throw new Error(message)
        if (!error.response) throw new Error('Cannot reach the WTP server. Check that the backend is running.')
      }
      throw error
    }
  }
  return (
    <AuthLayout formType="login">
      <section className="auth-form-card" aria-labelledby="login-title">
        <p className="auth-form-card__eyebrow">WELCOME BACK</p>
        <h1 id="login-title">Sign in to your account</h1>
        <p className="auth-form-card__intro">Use your official email and password to continue to your learning space.</p>
        <div className="auth-form-card__form"><LoginForm onSubmit={submit} /></div>
        <p className="auth-form-card__alternate">Need an account? <Link to="/register">Register as an employee</Link></p>
      </section>
    </AuthLayout>
  )
}
