const MESSAGES = {
    'auth/invalid-credential': 'Wrong email or password.',
    'auth/invalid-email': 'That email address is not valid.',
    'auth/user-disabled': 'This account has been disabled.',
    'auth/too-many-requests': 'Too many attempts. Wait a bit and try again.',
    'auth/email-already-in-use': 'An account with this email already exists. Sign in instead.',
    'auth/weak-password': 'The password must have at least 6 characters.',
    'auth/popup-closed-by-user': 'The Google sign-in window was closed.',
    'auth/cancelled-popup-request': 'The Google sign-in window was closed.',
    'auth/popup-blocked': 'The browser blocked the Google sign-in popup. Allow popups for this site.',
    'auth/account-exists-with-different-credential':
        'This email already uses another sign-in method. Sign in with that one.',
    'auth/operation-not-allowed':
        'This sign-in method is not enabled in Firebase (Authentication -> Sign-in method).',
    'auth/unauthorized-domain':
        'This domain is not authorized in Firebase (Authentication -> Settings -> Authorized domains).',
    'auth/invalid-api-key': 'Invalid Firebase API key. Check frontend/.env.local.',
    'auth/api-key-not-valid.-please-pass-a-valid-api-key.': 'Invalid Firebase API key. Check frontend/.env.local.',
    'auth/network-request-failed': 'Network error. Check your connection.',
}

export function firebaseErrorMessage(err) {
    return MESSAGES[err?.code] ?? err?.message ?? 'Something went wrong.'
}