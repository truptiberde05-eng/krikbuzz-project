import { useEffect } from 'react';
import { useForm } from 'react-hook-form';
import { yupResolver } from '@hookform/resolvers/yup';
import * as yup from 'yup';
import { Link, Navigate, useLocation } from 'react-router-dom';
import { useAppDispatch, useAppSelector } from '../store';
import { authActions } from '../store/authSlice';
import { ErrorBox } from '../components/States';

const loginSchema = yup.object({
  name: yup.string().default(''),
  email: yup.string().required('Email is required').email('Enter a valid email'),
  password: yup.string().required('Password is required'),
});
const signupSchema = loginSchema.shape({
  name: yup.string().default('').trim().matches(/^[\p{L}\p{M}\p{N} ._'-]{2,60}$/u, '2-60 letters, digits, spaces or . _ \' -'),
  password: yup.string().required('Password is required').min(8, 'At least 8 characters').max(72, 'At most 72 characters'),
});

type Form = yup.InferType<typeof loginSchema>;

export default function AuthPage({ mode }: { mode: 'login' | 'signup' }) {
  const signup = mode === 'signup';
  const dispatch = useAppDispatch();
  const { user, loading, error } = useAppSelector((s) => s.auth);
  const from = (useLocation().state as { from?: string } | null)?.from ?? '/matches';
  const { register, handleSubmit, formState: { errors } } =
    useForm<Form>({ resolver: yupResolver(signup ? signupSchema : loginSchema) });

  useEffect(() => { dispatch(authActions.errorCleared()); }, [dispatch, mode]);
  if (user) return <Navigate to={from} replace />;

  const submit = (v: Form) => dispatch(signup
    ? authActions.signupRequested({ name: v.name, email: v.email, password: v.password })
    : authActions.loginRequested({ email: v.email, password: v.password }));

  const field = (name: keyof Form, label: string, type = 'text', autoComplete = 'off') => (
    <label className="block">
      <span className="mb-1 block text-sm text-muted">{label}</span>
      <input className="input" type={type} autoComplete={autoComplete} aria-invalid={!!errors[name]} {...register(name)} />
      {errors[name] && <span className="text-sm text-red-300">{errors[name]?.message}</span>}
    </label>
  );

  return (
    <form className="card mx-auto max-w-sm space-y-4" onSubmit={handleSubmit(submit)} noValidate>
      <h1 className="font-score text-3xl font-bold">{signup ? 'Join the crowd' : 'Welcome back'}</h1>
      {signup && field('name', 'Name', 'text', 'name')}
      {field('email', 'Email', 'email', 'email')}
      {field('password', 'Password', 'password', signup ? 'new-password' : 'current-password')}
      {error && <ErrorBox message={error} />}
      <button className="btn w-full" disabled={loading}>{loading ? 'Please wait…' : signup ? 'Sign up' : 'Log in'}</button>
      <p className="text-center text-sm text-muted">
        {signup ? <>Have an account? <Link className="text-pitch" to="/login">Log in</Link></>
          : <>New here? <Link className="text-pitch" to="/signup">Sign up</Link></>}
      </p>
    </form>
  );
}
