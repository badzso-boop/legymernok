import { createHashRouter, Navigate, Outlet } from "react-router-dom";
import ChatWidget from "../components/chat/ChatWidget";
import { CookieConsentBanner } from "../components/shared/CookieConsentBanner";
import { useFeatureFlag } from "../hooks/useFeatureFlag";

const RootLayout = () => {
  // A chatbot widget alapértelmezetten KIKAPCSOLT (lásd V6 migráció seed adata),
  // admin a /admin/feature-flags oldalon tudja bekapcsolni.
  const chatbotEnabled = useFeatureFlag("ai_chatbot");

  return (
    <>
      <CookieConsentBanner />
      <Outlet />
      {chatbotEnabled && <ChatWidget />}
    </>
  );
};
import { CircularProgress } from "@mui/material";
import MainLayout from "../layouts/MainLayout";
import AdminLayout from "../layouts/AdminLayout";
import LandingPage from "../pages/LandingPage";
import LoginPage from "../pages/auth/LoginPage";
import RegisterPage from "../pages/auth/RegisterPage";
import UserList from "../pages/admin/cadets/UserList";
import UserEdit from "../pages/admin/cadets/UserEdit";
import StarSystemEdit from "../pages/admin/star-system/StarSystemEdit";
import StarSystemList from "../pages/admin/star-system/StarSystemList";
import SectorList from "../pages/admin/sector/SectorList";
import { useAuth } from "../context/AuthContext";
import type { JSX } from "react";
import ChangelogPage from "../pages/changelog/ChangelogPage";
import MissionList from "../pages/admin/missions/MissionList";
import RoleList from "../pages/admin/roles/RoleList";
import PermissionList from "../pages/admin/permissions/PermissionList";
import FeatureFlagList from "../pages/admin/feature-flags/FeatureFlagList";
import H5PLibraryList from "../pages/admin/h5p-libraries/H5PLibraryList";
import RoleEdit from "../pages/admin/roles/RoleEdit";
import LogList from "../pages/admin/adminlogs/LogList";
import MissionEditorPage from "../pages/mission-editor/MissionEditorPage";
import AdminDashboardPage from "../pages/admin/dashboard/AdminDashboardPage";
import QuizPlayerPage from "../pages/mission-forge/QuizPlayerPage";
import StarMapPage from "../pages/starmap/StarMapPage";
import SectorMapPage from "../pages/sector-map/SectorMapPage";
import StarSystemDetailPage from "../pages/star-system-detail/StarSystemDetailPage";
import MyForgePage from "../pages/mission-forge/MyForgePage";
import GroupPlayerPage from "../pages/play/GroupPlayerPage";
import ContentMissionPage from "../pages/play/ContentMissionPage";
import CodingMissionPage from "../pages/play/CodingMissionPage";
import H5PMissionPage from "../pages/play/H5PMissionPage";
import FeedbackPage from "../pages/feedback/FeedbackPage";
import DashboardPage from "../pages/dashboard/DashboardPage";
import ProfilePage from "../pages/profile/ProfilePage";
import SettingsPage from "../pages/settings/SettingsPage";

interface ProtectedRouteProps {
  children: JSX.Element;
  requiredRole?: string;
}

interface NavControl {
  id: string;
  labelKey: string; // Fordításhoz
  color: "red" | "blue" | "yellow" | "green";
  path: string;
  disabled?: boolean;
}

// A LOBBY és ARENA korábban itt állt, "disabled: true"-val, WIP-célpont
// nélkül (a /lobby és /arena route-ok sosem léteztek) — ezek a funkciók
// egyelőre elnapolásra kerültek. Helyettük a VISSZAJELZÉS gomb egy valódi,
// most elkészült funkcióra mutat, nem egy üres helyfoglalóra.
export const mainNavigationControls: NavControl[] = [
  {
    id: "STAR_SYSTEMS",
    labelKey: "controlPanel.starSystems",
    color: "red",
    path: "/sector-map",
  },
  {
    id: "MY_FORGE",
    labelKey: "controlPanel.myForge",
    color: "blue",
    path: "/my-forge",
  },
  {
    id: "FEEDBACK",
    labelKey: "controlPanel.feedback",
    color: "yellow",
    path: "/feedback",
  },
];

const ProtectedRoute = ({ children, requiredRole }: ProtectedRouteProps) => {
  const { hasRole, isLoading } = useAuth();

  if (isLoading) {
    return (
      <CircularProgress
        size={80}
        thickness={2}
        sx={{ color: "primary.main" }}
      />
    );
  }

  const token = localStorage.getItem("token");

  // 1. Alapvető token ellenőrzés
  if (!token) {
    return <Navigate to="/login" replace />;
  }

  // 2. Szerepkör ellenőrzés (csak ha specifikus role-t kérünk)
  if (requiredRole && !hasRole(requiredRole)) {
    // Ha admin felületre próbál lépni, de nem admin, küldjük a főoldalra
    return <Navigate to="/" replace />;
  }

  return children;
};

// A "/" route korábban MINDIG a LandingPage-et renderelte, bejelentkezett
// állapottól függetlenül — sikeres login után is ide navigált vissza a user,
// ami a nem-authentikált marketing oldalra dobta. Innentől a "/" a
// bejelentkezett kadétoknak a DashboardPage-et (pilótafülke) adja.
const HomeRoute = () => {
  const { isAuthenticated, isLoading } = useAuth();

  if (isLoading) {
    return (
      <CircularProgress
        size={80}
        thickness={2}
        sx={{ color: "primary.main" }}
      />
    );
  }

  return isAuthenticated ? <DashboardPage /> : <LandingPage />;
};

export const router = createHashRouter([
  {
    element: <RootLayout />,
    children: [
  // Minden publikus ÉS védett "sima" (nem admin) útvonal a MainLayout alatt
  // van — korábban csak a "/", "/login", "/register", "/changelog" volt
  // ide ágyazva, minden más (My Forge, Star Map, Star System részletek,
  // Profil, Beállítások, Feedback, misszió-lejátszók) a MainLayout
  // TESTVÉRE volt, nem gyereke — emiatt ezeken az oldalakon soha nem volt
  // navbar (se vissza, se nyelvváltó gomb). Most egységesen mindenhol van.
  {
    path: "/",
    element: <MainLayout />,
    children: [
      {
        path: "/",
        element: <HomeRoute />,
      },
      {
        path: "/login",
        element: <LoginPage />,
      },
      {
        path: "/register",
        element: <RegisterPage />,
      },
      {
        path: "/changelog",
        element: <ChangelogPage />,
      },
      {
        path: "forge",
        element: (
          // 2026-08-26: a Forge eddig bármely bejelentkezett usernek elérhető volt
          // (sima ProtectedRoute), csak a backend-hívások hasaltak el 403-mal. A kadétok
          // create-jogainak elvétele után ez már üres, hibás oldalt jelentene nekik —
          // ld. plans/pr0_retrieval_security_2026.md 2.4.1.
          <ProtectedRoute requiredRole="mission:create">
            <MissionEditorPage mode="forge" />
          </ProtectedRoute>
        ),
      },
      {
        path: "forge/:missionId",
        element: (
          <ProtectedRoute requiredRole="mission:create">
            <MissionEditorPage mode="forge" />
          </ProtectedRoute>
        ),
      },
      {
        path: "my-forge",
        element: (
          <ProtectedRoute requiredRole="mission:create">
            <MyForgePage />
          </ProtectedRoute>
        ),
      },
      {
        path: "play/quiz/:missionId",
        element: (
          <ProtectedRoute>
            <QuizPlayerPage />
          </ProtectedRoute>
        ),
      },
      {
        path: "play/group/:groupId",
        element: (
          <ProtectedRoute>
            <GroupPlayerPage />
          </ProtectedRoute>
        ),
      },
      {
        path: "play/content/:missionId",
        element: (
          <ProtectedRoute>
            <ContentMissionPage />
          </ProtectedRoute>
        ),
      },
      {
        path: "play/coding/:missionId",
        element: (
          <ProtectedRoute>
            <CodingMissionPage />
          </ProtectedRoute>
        ),
      },
      {
        path: "play/h5p/:missionId",
        element: (
          <ProtectedRoute>
            <H5PMissionPage />
          </ProtectedRoute>
        ),
      },
      {
        path: "sector-map",
        element: (
          <ProtectedRoute>
            <SectorMapPage />
          </ProtectedRoute>
        ),
      },
      {
        path: "star-map",
        element: (
          <ProtectedRoute>
            <StarMapPage />
          </ProtectedRoute>
        ),
      },
      {
        path: "star-map/:sectorId",
        element: (
          <ProtectedRoute>
            <StarMapPage />
          </ProtectedRoute>
        ),
      },
      {
        path: "star-systems/:id",
        element: (
          <ProtectedRoute>
            <StarSystemDetailPage />
          </ProtectedRoute>
        ),
      },
      {
        path: "feedback",
        element: (
          <ProtectedRoute>
            <FeedbackPage />
          </ProtectedRoute>
        ),
      },
      {
        path: "profile",
        element: (
          <ProtectedRoute>
            <ProfilePage />
          </ProtectedRoute>
        ),
      },
      {
        path: "profile/:id",
        element: (
          <ProtectedRoute>
            <ProfilePage />
          </ProtectedRoute>
        ),
      },
      {
        path: "settings",
        element: (
          <ProtectedRoute>
            <SettingsPage />
          </ProtectedRoute>
        ),
      },
    ],
  },

  // Védett Admin útvonalak
  {
    path: "/admin",
    element: (
      <ProtectedRoute requiredRole="ROLE_ADMIN">
        <AdminLayout />
      </ProtectedRoute>
    ),
    children: [
      {
        index: true, // Ez jelenti a "/admin" alapértelmezését
        element: <Navigate to="/admin/dashboard" replace />,
      },
      {
        path: "dashboard",
        element: <AdminDashboardPage />,
      },
      // Felhasználók kezelése
      {
        path: "users",
        element: <UserList />,
      },
      {
        path: "users/new",
        element: <UserEdit />,
      },
      {
        path: "users/:id",
        element: <UserEdit />,
      },
      // Szektorok kezelése (Sector Map, #38)
      {
        path: "sectors",
        element: <SectorList />,
      },
      // Csillagrendszerek kezelése
      {
        path: "star-systems",
        element: <StarSystemList />,
      },
      {
        path: "star-systems/new",
        element: <StarSystemEdit />,
      },
      {
        path: "star-systems/:id",
        element: <StarSystemEdit />,
      },
      // Egyéb (Work in Progress) menüpontok
      {
        path: "courses",
        element: <div>Kurzusok fejlesztés alatt...</div>,
      },
      {
        path: "missions",
        element: <MissionList />,
      },
      {
        path: "missions/new",
        element: <MissionEditorPage mode="admin" />,
      },
      {
        path: "missions/:id",
        element: <MissionEditorPage mode="admin" />,
      },
      {
        path: "roles",
        element: <RoleList />,
      },
      {
        path: "roles/new",
        element: <RoleEdit />,
      },
      {
        path: "roles/:id",
        element: <RoleEdit />,
      },
      {
        path: "permissions",
        element: <PermissionList />,
      },
      {
        path: "feature-flags",
        element: <FeatureFlagList />,
      },
      {
        path: "h5p-libraries",
        element: <H5PLibraryList />,
      },
      {
        path: "logs",
        element: <LogList />,
      },
    ],
  },
  ]},  // RootLayout children zárás
]);
