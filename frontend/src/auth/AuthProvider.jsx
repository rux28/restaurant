import { useCallback, useEffect, useRef, useState } from 'react'
import {
    createUserWithEmailAndPassword,
    onAuthStateChanged,
    sendEmailVerification,
    signInWithEmailAndPassword,
    signInWithPopup,
    signOut,
    updateProfile,
} from 'firebase/auth'
import { auth, googleProvider } from '../firebase'
import api, { apiErrorMessage } from '../api/client'
import { firebaseErrorMessage } from './firebaseErrors'
import { AuthContext } from './authContext'

/*
 * Login flow:
 * 1. The user signs in with Firebase (Google popup or email/password).
 * 2. onAuthStateChanged fires; we call GET /api/users/me with the ID token.
 * 3. The backend verifies the token, finds or creates the USERS row and returns it (with the role).
 * 4. If the backend refuses (disabled account, unverified staff email...), we sign out of Firebase
 *    so the UI never shows someone as "logged in" without a backend profile.
 */
export function AuthProvider({ children }) {
    const [profile, setProfile] = useState(null) // UserDto from the backend
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState(null)
    // While registering, we load the profile ourselves (after setting the display name)
    const registering = useRef(false)

    const loadProfile = useCallback(async (firebaseUser) => {
        setLoading(true)
        try {
            const { data } = await api.get('/api/users/me')
            setProfile(data)
            setError(null)
        } catch (err) {
            let message = apiErrorMessage(err)
            // Staff accounts created by a manager must verify their email before the first login
            if (err.response?.status === 403 && /verify your email/i.test(message) && !firebaseUser.emailVerified) {
                try {
                    await sendEmailVerification(firebaseUser)
                    message += `. We sent a verification link to ${firebaseUser.email}. Open it, then sign in again.`
                } catch {
                    message += '. Check your inbox for the verification link, then sign in again.'
                }
            }
            setProfile(null)
            setError(message)
            await signOut(auth)
        } finally {
            setLoading(false)
        }
    }, [])

    useEffect(() => {
        const unsubscribe = onAuthStateChanged(auth, (firebaseUser) => {
            if (!firebaseUser) {
                setProfile(null)
                setLoading(false)
                return
            }
            if (registering.current) return
            loadProfile(firebaseUser)
        })
        return unsubscribe
    }, [loadProfile])

    const runFirebase = async (action) => {
        setError(null)
        try {
            await action()
        } catch (err) {
            setError(firebaseErrorMessage(err))
        }
    }

    const loginWithGoogle = () => runFirebase(() => signInWithPopup(auth, googleProvider))

    const loginWithEmail = (email, password) =>
        runFirebase(() => signInWithEmailAndPassword(auth, email, password))

    const register = (name, email, password) =>
        runFirebase(async () => {
            registering.current = true
            try {
                const { user } = await createUserWithEmailAndPassword(auth, email, password)
                await updateProfile(user, { displayName: name })
                // Force a new token so it carries the "name" claim the backend stores
                await user.getIdToken(true)
                await loadProfile(user)
            } finally {
                registering.current = false
            }
        })

    const logout = async () => {
        setError(null)
        await signOut(auth)
    }

    const value = {
        profile,
        loading,
        error,
        isAuthenticated: profile !== null,
        loginWithGoogle,
        loginWithEmail,
        register,
        logout,
        refreshProfile: () => auth.currentUser && loadProfile(auth.currentUser),
    }

    return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}