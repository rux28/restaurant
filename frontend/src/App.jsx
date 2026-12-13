import { Navigate, Route, Routes } from 'react-router-dom'
import ProtectedRoute from './components/ProtectedRoute'
import LoginPage from './pages/LoginPage'
import HomePage from './pages/HomePage'
import StaffPage from "./pages/StaffPage.jsx";
import MenuManagementPage from "./pages/MenuManagementPage.jsx";
import MenuPage from "./pages/MenuPage.jsx";
import TablesManagementPage from "./pages/TablesManagementPage.jsx";
import FloorPlanPage from "./pages/FloorPlanPage.jsx";

function App() {
  return (
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/menu" element={<MenuPage />} />

        <Route element={<ProtectedRoute />}>
          <Route path="/" element={<HomePage />} />
        </Route>

        <Route element={<ProtectedRoute roles={['MANAGER']} />}>
          <Route path="/manager/staff" element={<StaffPage />} />
          <Route path="/manager/menu" element={<MenuManagementPage />} />
          <Route path="/manager/tables" element={<TablesManagementPage />} />
        </Route>

        <Route element={<ProtectedRoute roles={['WAITER', 'MANAGER']} />}>
          <Route path="/waiter/tables" element={<FloorPlanPage />} />
        </Route>

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
  )
}

export default App