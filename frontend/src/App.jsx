import { Navigate, Route, Routes } from 'react-router-dom'
import ProtectedRoute from './components/ProtectedRoute'
import LoginPage from './pages/LoginPage'
import HomePage from './pages/HomePage'

function App() {
  return (
      <Routes>
        <Route path="/login" element={<LoginPage />} />

        <Route element={<ProtectedRoute />}>
          <Route path="/" element={<HomePage />} />
        </Route>

        {/* Role-only pages go in their own group, e.g.:
      <Route element={<ProtectedRoute roles={['MANAGER']} />}>
        <Route path="/manager/staff" element={<StaffPage />} />
      </Route> */}

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
  )
}

export default App