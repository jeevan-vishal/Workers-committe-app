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

const PROFILE_CACHE_KEY = 'workers_committee_profile'

function readCachedProfile(activeSession) {
  try {
    const raw = JSON.parse(localStorage.getItem(PROFILE_CACHE_KEY))
    if (!raw || !activeSession?.user?.id) return null
    const id = raw.employeeId || raw.employee_id
    if (id && id.toLowerCase() === String(activeSession.user.id).toLowerCase()) return normalizeMember(raw)
    return null
  } catch {
    return null
  }
}

function saveCachedProfile(profile) {
  try {
    if (profile) localStorage.setItem(PROFILE_CACHE_KEY, JSON.stringify(profile))
    else localStorage.removeItem(PROFILE_CACHE_KEY)
  } catch {}
}

export function AuthProvider({ children }) {
  const [session, setSession] = useState(null)
  const [member, setMember] = useState(null)
  const [loading, setLoading] = useState(true)
  const [theme, setTheme] = useState(localStorage.getItem('theme') || 'light')

  const applyProfileForSession = async (activeSession) => {
    if (!activeSession) {
      saveCachedProfile(null)
      setMember(null)
      return
    }
    const cached = readCachedProfile(activeSession)
    setMember((prev) => prev || cached)
    const { data, invalidAuth } = await supabase.from('members').select('*').eq('id', activeSession.user.id).single()
    if (data) {
      const normalized = normalizeMember(data)
      saveCachedProfile(normalized)
      setMember(normalized)
    } else if (invalidAuth) {
      saveCachedProfile(null)
      await supabase.auth.signOut()
      setSession(null)
      setMember(null)
    } else {
      setMember((prev) => prev || cached || { employeeId: activeSession.user.id, role: activeSession.user.role })
    }
  }

  const refreshMember = async () => {
    await applyProfileForSession(session)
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
    applyProfileForSession(session)
  }, [session])

  const signOut = async () => {
    saveCachedProfile(null)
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
