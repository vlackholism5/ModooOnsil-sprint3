import { useCallback, useState } from "react";
import { Login } from "./components/Login";
import { Greenhouses } from "./components/Greenhouses";

export default function App() {
  const [token, setToken] = useState<string | null>(null);
  const [notice, setNotice] = useState("");
  const expired = useCallback(() => {
    setToken(null);
    setNotice("로그인이 만료되었습니다. 다시 로그인해 주세요.");
  }, []);
  const logout = useCallback(() => {
    setToken(null);
    setNotice("로그아웃되었습니다.");
  }, []);
  return token ? (
    <Greenhouses token={token} onExpired={expired} onLogout={logout} />
  ) : (
    <Login
      notice={notice}
      onLogin={(value) => {
        setNotice("");
        setToken(value);
      }}
    />
  );
}
