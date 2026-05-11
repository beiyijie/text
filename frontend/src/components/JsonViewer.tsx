export default function JsonViewer({ value }: { value?: string }) {
  let text = value || '';
  try {
    text = JSON.stringify(JSON.parse(text), null, 2);
  } catch {
    // Keep raw text for non-JSON payloads.
  }
  return <pre className="json-block">{text || '-'}</pre>;
}
