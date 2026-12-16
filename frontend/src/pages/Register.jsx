import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api';

export default function Register() {
  const navigate = useNavigate();
  const [form, setForm] = useState({ name: '', email: '', phone: '', password: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const set = (key) => (e) => setForm({ ...form, [key]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      await api('/auth/register', { method: 'POST', body: form });
      navigate('/login', { state: { registered: true } });
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="page narrow">
      <form className="card form" onSubmit={submit}>
        <h1>Create an account</h1>
        <label>Name<input autoComplete="name" value={form.name} onChange={set('name')} required maxLength="80" /></label>
        <label>Email<input type="email" autoComplete="email" value={form.email} onChange={set('email')} required /></label>
        <label>Phone (10 digits)<input type="tel" inputMode="numeric" autoComplete="tel" pattern="[0-9]{10}" value={form.phone} onChange={set('phone')} required /></label>
        <label>Password (at least 6 characters)<input type="password" autoComplete="new-password" minLength="6" value={form.password} onChange={set('password')} required /></label>
        {error && <p className="msg error" role="alert">{error}</p>}
        <button className="btn" disabled={busy}>{busy ? 'Creating…' : 'Create account'}</button>
        <p className="small">Already have an account? <Link to="/login">Log in</Link></p>
      </form>
    </div>
  );
}
