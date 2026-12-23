export default function Wordmark({ compact = false }) {
  return (
    <span className="wordmark">
      {!compact && <img src="/favicon.svg" width="40" height="40" alt="" />}
      <span>RePlast</span>
    </span>
  );
}
