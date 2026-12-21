import { useEffect, useState } from 'react'
import { ArrowLeft, BriefcaseBusiness, Mail, UserRound } from 'lucide-react'
import { Link } from 'react-router-dom'
import { useAuth } from '../../auth/AuthProvider'
import { userApi } from '../../../services/platformApi'
import type { UserRecord } from '../../../services/apiTypes'
import { apiErrorMessage } from '../../../services/apiError'

export function EmployeeProfilePage() {
  const { user } = useAuth()
  const [profile, setProfile] = useState<UserRecord | null>(null)
  const [error, setError] = useState('')
  useEffect(() => {
    if (!user) return
    let active = true
    userApi.get(user.userId).then((data) => { if (active) setProfile(data) }).catch((cause) => { if (active) setError(apiErrorMessage(cause)) })
    return () => { active = false }
  }, [user])
  return <div className="mx-auto max-w-5xl space-y-7"><nav className="flex items-center gap-2 text-sm text-slate-500"><Link to="/employee" className="hover:text-brand-primary hover:underline">Employee workspace</Link><span>/</span><span>Profile</span></nav><header><p className="text-sm font-semibold text-brand-primary">Employee workspace</p><h1 className="mt-1 text-3xl font-semibold">My Profile</h1></header>{error && <p role="alert" className="rounded-lg bg-red-50 p-4 text-sm text-red-800">{error}</p>}<section className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm"><div className="border-b border-slate-100 bg-gradient-to-r from-brand-soft to-white px-6 py-6"><div className="flex items-center gap-4"><span className="flex size-12 items-center justify-center rounded-xl bg-white text-brand-primary"><UserRound size={23} /></span><div><p className="text-xs font-semibold uppercase tracking-wide text-brand-dark-blue">Account information</p><h2 className="mt-1 text-xl font-semibold">{profile?.fullName ?? 'Loading profile…'}</h2></div></div></div><div className="p-6 sm:p-8"><dl className="grid gap-x-8 gap-y-6 sm:grid-cols-2"><Field label="Full name" value={profile?.fullName} icon={UserRound} /><Field label="Email" value={profile?.email} icon={Mail} /><Field label="Role" value={profile?.role} icon={BriefcaseBusiness} /><Field label="Account status" value={profile?.accountStatus} icon={BriefcaseBusiness} /></dl><p className="mt-6 text-sm text-slate-500">Employee code, department, and profile editing are not exposed by the current self-service API.</p><Link to="/employee" className="mt-6 inline-flex items-center gap-2 text-sm font-semibold text-brand-primary"><ArrowLeft size={16} /> Back to Home</Link></div></section></div>
}
function Field({ label, value, icon: Icon }: { label: string; value?: string; icon: typeof UserRound }) { return <div className="flex gap-3"><Icon size={17} className="mt-0.5 text-slate-400" /><div><dt className="text-xs font-medium uppercase text-slate-500">{label}</dt><dd className="mt-1 text-sm font-medium text-slate-800">{value || 'Loading…'}</dd></div></div> }
