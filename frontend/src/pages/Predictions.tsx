import { useForm } from 'react-hook-form';
import { yupResolver } from '@hookform/resolvers/yup';
import * as yup from 'yup';
import { Link } from 'react-router-dom';
import { Lock } from 'lucide-react';
import type { Bucket, Prediction } from '../api/types';
import { useRequest } from '../hooks/useRequest';
import { useAppSelector } from '../store';
import { useMatch } from './MatchCentre';
import { ErrorBox, Success } from '../components/States';

const buckets: Bucket[] = ['0-5', '6-10', '11+'];
const schema = yup.object({ bucket: yup.string<Bucket>().oneOf(buckets).required('Pick a range') });
type Form = yup.InferType<typeof schema>;

export default function Predictions() {
  const { match } = useMatch();
  const user = useAppSelector((s) => s.auth.user);
  const over = match.openPredictionOver;
  const { data, loading, error, run } = useRequest<Prediction>(`predict:${match.id}:${match.currentInnings}:${over}`, 'predict');
  const { register, handleSubmit, formState: { errors } } =
    useForm<Form>({ resolver: yupResolver(schema), defaultValues: { bucket: '6-10' } });

  if (!user) return <p className="card"><Link className="text-pitch" to="/login">Log in</Link> to make predictions.</p>;
  if (!over) return <p className="card flex items-center gap-2"><Lock size={18} aria-hidden /> Predictions are closed for this innings.</p>;

  return (
    <form className="card max-w-md space-y-4" noValidate
      onSubmit={handleSubmit((v) => run(match.id, { innings: match.currentInnings, over, bucket: v.bucket }))}>
      <div>
        <h2 className="font-score text-2xl font-bold">Predict over {over}</h2>
        <p className="text-sm text-muted">Locks on the first delivery of the over. Right range 10 pts, the range next to it 3 pts, otherwise 0.</p>
      </div>
      <fieldset>
        <legend className="mb-1 text-sm text-muted">Total runs in the over</legend>
        <div className="flex gap-4">
          {buckets.map((b) => (
            <label key={b} className="flex items-center gap-2">
              <input type="radio" className="h-4 w-4 accent-green-500" value={b} {...register('bucket')} /> {b}
            </label>
          ))}
        </div>
        {errors.bucket && <span className="text-sm text-red-300">{errors.bucket.message}</span>}
      </fieldset>
      {error && <ErrorBox message={error} />}
      {data && <Success message={`Locked in: ${data.bucket} runs.`} />}
      <button className="btn w-full" disabled={loading || !!data}>{loading ? 'Saving…' : 'Submit prediction'}</button>
      <p className="text-sm text-muted">Your results are on your <Link className="text-pitch" to="/profile">profile</Link>.</p>
    </form>
  );
}
