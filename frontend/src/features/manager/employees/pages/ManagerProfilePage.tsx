import { useEffect, useState } from 'react'
import { BriefcaseBusiness, Mail, UserRound } from 'lucide-react'
import { useAuth } from '../../../auth/AuthProvider'
import { userApi } from '../../../../services/platformApi'
import type { UserRecord } from '../../../../services/apiTypes'
import { apiErrorMessage } from '../../../../services/apiError'

export function ManagerProfilePage() {
  const { user } = useAuth()
  const [profile, setProfile] = useState<UserRecord | null>(null)
  const [error, setError] = useState('')
  useEffect(() => {
    if (!user) return
    let active = true
    userApi.get(user.userId).then((data) => { if (active) setProfile(data) }).catch((cause) => { if (active) setError(apiErrorMessage(cause)) })
    return () => { active = false }
  }, [user])
  return <div className="mx-auto max-w-5xl space-y-7"><header><p className="text-sm font-semibold text-brand-primary">Manager workspace</p><h1 className="mt-1 text-3xl font-semibold">Manager profile</h1><p className="mt-2 text-sm text-slate-600">Account information available from WTP.</p></header>{error && <p role="alert" className="rounded-lg bg-red-50 p-4 text-sm text-red-800">{error}</p>}<section className="rounded-2xl border border-slate-200 bg-white shadow-sm"><div className="border-b border-slate-100 bg-gradient-to-r from-brand-soft to-white px-6 py-6"><h2 className="text-xl font-semibold">{profile?.fullName ?? 'Loading profile…'}</h2></div><dl className="grid gap-6 p-6 sm:grid-cols-2"><Field label="Email" value={profile?.email} icon={Mail} /><Field label="Role" value={profile?.role} icon={BriefcaseBusiness} /><Field label="Account status" value={profile?.accountStatus} icon={UserRound} /></dl><p className="px-6 pb-6 text-sm text-slate-500">Profile editing and additional employment details are not available in the backend API.</p></section></div>
}
function Field({ label, value, icon: Icon }: { label: string; value?: string; icon: typeof UserRound }) { return <div className="flex gap-3"><Icon size={17} className="mt-0.5 text-slate-400" /><div><dt className="text-xs font-medium uppercase text-slate-500">{label}</dt><dd className="mt-1 text-sm font-medium text-slate-800">{value || 'Loading…'}</dd></div></div> }
