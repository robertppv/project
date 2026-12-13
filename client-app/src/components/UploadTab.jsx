import { useRef, useState } from "react";
import { uploadImages } from "../api";
import Alert from "./Alert";

export default function UploadTab() {
  const [msg, setMsg] = useState(null);
  const [busy, setBusy] = useState(false);
  const fileRef = useRef(null);

  async function onUpload() {
    const files = fileRef.current?.files;
    if (!files || files.length === 0) {
      setMsg({ type: "warning", text: "Please choose at least one image." });
      return;
    }
    setBusy(true);
    setMsg({ type: "info", text: "Uploading…" });
    try {
      const list = await uploadImages(files);
      setMsg({
        type: "success",
        text: `Uploaded ${list.length} image(s). The AI agent will propose drafts shortly.`,
      });
      if (fileRef.current) fileRef.current.value = "";
    } catch (e) {
      setMsg({ type: "danger", text: "Upload failed: " + e.message });
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="card bg-white">
      <div className="card-body">
        <h5 className="card-title">Upload raw product photos</h5>
        <p className="text-muted">
          Uploaded images become <code>PENDING</code> and are picked up automatically by the
          background AI vision agent, which proposes product drafts.
        </p>
        <input type="file" accept="image/*" multiple ref={fileRef} className="form-control mb-2" />
        <button className="btn btn-primary" onClick={onUpload} disabled={busy}>
          {busy ? "Uploading…" : "Upload"}
        </button>
        <div className="mt-3">{msg && <Alert type={msg.type}>{msg.text}</Alert>}</div>
      </div>
    </div>
  );
}
