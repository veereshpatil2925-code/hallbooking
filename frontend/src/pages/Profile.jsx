import { useState } from 'react';
import { api } from '../api';
import { useAuth } from '../auth';

// Change name, phone and password.
export default function Profile() {
  const { user, setUser } = useAuth();
  const [name, setName] = useState(user.name);
  const [phone, setPhone] = useState(user.phone || '');
  const [profileMsg, setProfileMsg] = useState(null);
  const [current, setCurrent] = useState('');
  const [password, setPassword] = useState('');
  const [confirm, setConfirm] = useState('');
  const [passMsg, setPassMsg] = useState(null);

  const saveProfile = async (e) => {
    e.preventDefault();
    try {
      const u = await api('/my/profile', { method: 'PUT', body: { name, phone } });
      setUser(u);
      setProfileMsg({ ok: true, text: 'Profile saved' });
    } catch (err) { setProfileMsg({ ok: false, text: err.message }); }
  };

  const savePassword = async (e) => {
    e.preventDefault();
    try {
      const res = await api('/my/password', { method: 'POST', body: { current, password, confirm } });
      setPassMsg({ ok: true, text: res.message });
      setCurrent(''); setPassword(''); setConfirm('');
    } catch (err) { setPassMsg({ ok: false, text: err.message }); }
  };

  return (
    <div className="page narrow">
      <h1>My <span className="grad">profile</span></h1>
      <form className="card form" onSubmit={saveProfile}>
        <h2>Your details</h2>
        <label>Email<input value={user.email} disabled /></label>
        <label>Name<input value={name} onChange={(e) => setName(e.target.value)} required maxLength="80" /></label>
        <label>Phone<input value={phone} onChange={(e) => setPhone(e.target.value)} inputMode="numeric" required /></label>
        {profileMsg && <p className={`msg ${profileMsg.ok ? 'ok' : 'error'}`}>{profileMsg.text}</p>}
        <button className="btn">Save details</button>
      </form>
      <form className="card form" onSubmit={savePassword}>
        <h2>Change password</h2>
        <label>Current password<input type="password" autoComplete="current-password" value={current} onChange={(e) => setCurrent(e.target.value)} required /></label>
        <label>New password<input type="password" autoComplete="new-password" minLength="6" value={password} onChange={(e) => setPassword(e.target.value)} required /></label>
        <label>Repeat new password<input type="password" autoComplete="new-password" value={confirm} onChange={(e) => setConfirm(e.target.value)} required /></label>
        {passMsg && <p className={`msg ${passMsg.ok ? 'ok' : 'error'}`}>{passMsg.text}</p>}
        <button className="btn">Change password</button>
      </form>
    </div>
  );
}
