import { Route, Routes } from 'react-router-dom';
import Layout from './components/Layout';
import ProtectedRoute from './components/ProtectedRoute';
import { Empty } from './components/States';
import Admin from './pages/Admin';
import Ask from './pages/Ask';
import AuthPage from './pages/AuthPage';
import Chat from './pages/Chat';
import Commentary from './pages/Commentary';
import Landing from './pages/Landing';
import Leaderboard from './pages/Leaderboard';
import MatchCentre from './pages/MatchCentre';
import Matches from './pages/Matches';
import Predictions from './pages/Predictions';
import Profile from './pages/Profile';
import Scorecard from './pages/Scorecard';

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<Landing />} />
        <Route path="login" element={<AuthPage key="login" mode="login" />} />
        <Route path="signup" element={<AuthPage key="signup" mode="signup" />} />
        <Route path="matches" element={<Matches />} />
        <Route path="matches/:id" element={<MatchCentre />}>
          <Route index element={<Scorecard />} />
          <Route path="commentary" element={<Commentary />} />
          <Route path="predictions" element={<Predictions />} />
          <Route path="leaderboard" element={<Leaderboard />} />
          <Route path="chat" element={<Chat />} />
          <Route path="ask" element={<Ask />} />
        </Route>
        <Route path="profile" element={<ProtectedRoute><Profile /></ProtectedRoute>} />
        <Route path="admin" element={<ProtectedRoute role="ADMIN"><Admin /></ProtectedRoute>} />
        <Route path="*" element={<Empty message="Page not found." />} />
      </Route>
    </Routes>
  );
}
