import { useForm } from 'react-hook-form';
import { Link } from 'react-router-dom';
import { Bot, Database } from 'lucide-react';
import type { Answer } from '../api/types';
import { useRequest } from '../hooks/useRequest';
import { useAppSelector } from '../store';
import { useMatch } from './MatchCentre';
import { ErrorBox, Loading } from '../components/States';

const examples = ['What is the score?', 'Who is the top scorer?', 'Who is the best bowler?', 'How many sixes?'];

export default function Ask() {
  const { match } = useMatch();
  const user = useAppSelector((s) => s.auth.user);
  const { data, loading, error, run } = useRequest<Answer>(`ask:${match.id}`, 'ask');
  const { register, handleSubmit, setValue } = useForm<{ question: string }>();
  if (!user) return <p className="card"><Link className="text-pitch" to="/login">Log in</Link> to ask about the match.</p>;

  const ask = (question: string) => run(match.id, question);
  return (
    <div className="card space-y-4">
      <form className="flex gap-2" onSubmit={handleSubmit(({ question }) => question.trim() && ask(question))}>
        <input className="input" maxLength={300} placeholder="Ask about this match" aria-label="Question" {...register('question')} />
        <button className="btn" disabled={loading}>Ask</button>
      </form>
      <div className="flex flex-wrap gap-2">
        {examples.map((q) => (
          <button key={q} type="button" className="btn-ghost !py-1 text-sm" onClick={() => { setValue('question', q); ask(q); }}>{q}</button>
        ))}
      </div>
      {loading && <Loading label="Checking the scorebook…" />}
      {error && <ErrorBox message={error} />}
      {data && !loading && (
        <article className="animate-in rounded-xl border border-line bg-ink p-4" aria-live="polite">
          <p className="text-sm text-muted">{data.question}</p>
          <p className="mt-1 text-lg">{data.answer}</p>
          <p className="mt-2 flex items-center gap-1 text-xs text-muted">
            {data.source === 'GROQ' ? <><Bot size={14} aria-hidden /> Facts chosen by Groq from match records</>
              : <><Database size={14} aria-hidden /> Answered from match records</>}
          </p>
        </article>
      )}
    </div>
  );
}
