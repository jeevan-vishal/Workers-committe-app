import { createContext, useContext, useEffect, useState } from 'react'
import { supabase } from '../services/supabase'

const AuthContext = createContext(null)

function normalizeMember(row) {
  if (!row) return row
  return {
    ...row,
    fullName: row.fullName ?? row.full_name,
    employeeId: row.employeeId ?? row.employee_id,
    phoneNumber: row.phoneNumber ?? row.phone_number,
    profilePhotoUrl: row.profilePhotoUrl ?? row.profile_photo_url,
    committeeRole: row.committeeRole ?? row.committee_role,
    preferredLanguage: row.preferredLanguage ?? row.preferred_language,
    dateOfBirth: row.dateOfBirth ?? row.date_of_birth,
    isActive: row.isActive ?? row.is_active,
  }
}

export function AuthProvider({ children }) {
  const [session, setSession] = useState(null)
  const [member, setMember] = useState(null)
  const [loading, setLoading] = useState(true)
  const [theme, setTheme] = useState(localStorage.getItem('theme') || 'light')

  const refreshMember = async () => {
    if (!session) return
    const { data } = await supabase.from('members').select('*').eq('id', session.user.id).single()
    setMember(normalizeMember(data))
  }

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', theme)
    localStorage.setItem('theme', theme)
  }, [theme])

  useEffect(() => {
    supabase.auth.getSession().then(({ data }) => {
      setSession(data.session)
      setLoading(false)
    })
    const { data: listener } = supabase.auth.onAuthStateChange((_event, newSession) => {
      setSession(newSession)
    })
    return () => listener.subscription.unsubscribe()
  }, [])

  useEffect(() => {
    async function loadProfile() {
      if (!session) { setMember(null); return }
      const { data } = await supabase.from('members').select('*').eq('id', session.user.id).single()
      setMember(normalizeMember(data))
    }
    loadProfile()
  }, [session])

  const signOut = async () => {
    await supabase.auth.signOut()
    setSession(null)
    setMember(null)
  }

  return (
    <AuthContext.Provider value={{ session, member, loading, signOut, theme, setTheme, refreshMember }}>
      {children}
    </AuthContext.Provider>
  )
}

export const useAuth = () => useContext(AuthContext)
