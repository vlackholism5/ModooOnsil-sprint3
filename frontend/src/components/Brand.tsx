import logoMark from "../assets/logo-mark.svg";

export function Brand() {
  return (
    <span className="brand">
      <img className="brand-mark" src={logoMark} alt="" />
      <span>모두의 온실</span>
    </span>
  );
}
