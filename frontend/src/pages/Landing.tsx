import { Link } from 'react-router-dom';
import { Bot, MessageSquare, Target, Zap } from 'lucide-react';

const features = [
  { icon: Zap, title: 'Ball-by-ball live', text: 'Scores arrive over WebSocket. Drop out and every missed delivery is replayed.' },
  { icon: Target, title: 'Predict each over', text: 'Call the runs and wickets before the over starts and climb the leaderboard.' },
  { icon: MessageSquare, title: 'Fan chat', text: 'Talk cricket with a moderated, rate-limited live chat.' },
  { icon: Bot, title: 'Ask the Match', text: 'Questions answered from the recorded scorecard, not from guesses.' },
];

export default function Landing() {
  return (
    <div className="space-y-10 py-8">
      <section className="text-center">
        <p className="mb-3 inline-block rounded-full border border-pitch/40 px-3 py-1 text-sm text-pitch">Real-time match centre with AI</p>
        <h1 className="font-score text-5xl font-bold sm:text-7xl">Every ball. <span className="text-pitch">Live.</span></h1>
        <p className="mx-auto mt-3 max-w-xl text-muted">Follow a simulated T20 with live commentary, predictions and fan chat. All teams and players are fictional.</p>
        <div className="mt-6 flex justify-center gap-3">
          <Link to="/matches" className="btn">Watch live</Link>
          <Link to="/signup" className="btn-ghost">Create account</Link>
        </div>
      </section>
      <section className="grid gap-4 sm:grid-cols-2">
        {features.map(({ icon: Icon, title, text }) => (
          <article key={title} className="card">
            <Icon className="mb-2 text-pitch" aria-hidden />
            <h2 className="font-semibold">{title}</h2>
            <p className="text-sm text-muted">{text}</p>
          </article>
        ))}
      </section>
    </div>
  );
}
