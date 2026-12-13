import { Navigate, Route, Routes } from 'react-router-dom'
import ProtectedRoute from './components/ProtectedRoute'
import LoginPage from './pages/LoginPage'
import HomePage from './pages/HomePage'
import StaffPage from "./pages/StaffPage.jsx";
import MenuManagementPage from "./pages/MenuManagementPage.jsx";

function App() {
  return (
      <Routes>
        <Route path="/login" element={<LoginPage />} />

        <Route element={<ProtectedRoute />}>
          <Route path="/" element={<HomePage />} />
        </Route>

        <Route element={<ProtectedRoute roles={['MANAGER']} />}>
          <Route path="/manager/staff" element={<StaffPage />} />
          <Route path="/manager/menu" element={<MenuManagementPage />} />
        </Route>

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
  )
}

export default App