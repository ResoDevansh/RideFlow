import { Navigate, Route, Routes } from "react-router-dom";
import { useAuth } from "./auth";
import { AuthPage } from "./pages/AuthPage";
import { DriverPage } from "./pages/DriverPage";
import { LandingPage } from "./pages/LandingPage";
import { RiderPage } from "./pages/RiderPage";

function HomeRedirect() {
  const { session } = useAuth();
  if (!session) return <LandingPage />;
  return <Navigate to={session.role === "DRIVER" ? "/driver" : "/rider"} replace />;
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<HomeRedirect />} />
      <Route path="/auth" element={<AuthPage />} />
      <Route path="/rider" element={<RiderPage />} />
      <Route path="/driver" element={<DriverPage />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
