import { useState } from "react";
import { Button, TextInput } from "krds-react";
import type { FormEvent } from "react";
import { login } from "../api/client";
import { Brand } from "./Brand";

export function Login({ onLogin, notice }: { onLogin: (token: string) => void; notice: string }) {
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (loading) return;
    setError("");
    setLoading(true);
    try {
      onLogin(await login(username.trim(), password));
      setPassword("");
    } catch (err) {
      setError(err instanceof Error ? err.message : "연결을 확인하고 다시 시도해 주세요.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="auth-page">
      <div className="auth-content">
        <Brand />
        <div className="intro">
          <p className="eyebrow">함께 가꾸는 더 나은 일상</p>
          <h1>
            반가워요,
            <br />
            모두의온실입니다
          </h1>
          <p>로그인하고 내 온실을 살펴보세요.</p>
        </div>
        <form onSubmit={submit} className="login-form">
          <label htmlFor="username">아이디</label>
          <TextInput
            id="username"
            autoComplete="username"
            maxLength={20}
            aria-describedby={error ? "login-feedback" : undefined}
            value={username}
            onChange={setUsername}
            required
          />
          <label htmlFor="password">비밀번호</label>
          <div className="password-field">
            <TextInput
              id="password"
              type={showPassword ? "text" : "password"}
              autoComplete="current-password"
              maxLength={20}
              aria-describedby={error ? "login-feedback" : undefined}
              value={password}
              onChange={setPassword}
              required
            />
            <Button
              type="button"
              variant="text"
              className="show-button"
              aria-label={showPassword ? "비밀번호 숨기기" : "비밀번호 보기"}
              aria-pressed={showPassword}
              aria-controls="password"
              onClick={() => setShowPassword(!showPassword)}
            >
              {showPassword ? "숨기기" : "보기"}
            </Button>
          </div>
          {(error || notice) && (
            <p id="login-feedback" className="form-error" role="alert">
              {error || notice}
            </p>
          )}
          <Button variant="primary" className="login-submit" disabled={loading} type="submit">
            {loading ? "로그인 중…" : "로그인"}
          </Button>
        </form>
      </div>
      <p className="auth-footer">모두의온실과 함께 오늘을 기록해요</p>
    </main>
  );
}
