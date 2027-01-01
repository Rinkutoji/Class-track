import { useState } from 'react';
import { errorMessage, fieldErrors } from '../utils/errors.js';
import Alert from './Alert.jsx';
import Button from './Button.jsx';
import SecondaryButton from './SecondaryButton.jsx';
import SelectField from './SelectField.jsx';
import TextField from './TextField.jsx';

/** Passwords are sent as typed. Everything else is trimmed, and empty means "no value". */
function clean(fields, values) {
  return Object.fromEntries(
    fields.map(({ name, type }) => {
      const value = values[name] ?? '';
      if (type === 'password') return [name, value];
      return [name, String(value).trim() || null];
    }),
  );
}

/** A form described by a list of fields. The server's validation messages appear under them. */
export default function RecordForm({ title, fields, initial = {}, submitLabel = 'Save', onSubmit, onCancel }) {
  const [values, setValues] = useState(() =>
    Object.fromEntries(fields.map(({ name, options }) => [name, initial[name] ?? options?.[0]?.[0] ?? ''])),
  );
  const [errors, setErrors] = useState({});
  const [failure, setFailure] = useState(null);
  const [busy, setBusy] = useState(false);

  async function submit(event) {
    event.preventDefault();
    const missing = Object.fromEntries(
      fields
        .filter(({ name, required }) => required && !String(values[name]).trim())
        .map(({ name }) => [name, 'This field is required']),
    );
    setErrors(missing);
    setFailure(null);
    if (Object.keys(missing).length) return;

    setBusy(true);
    try {
      await onSubmit(clean(fields, values));
    } catch (error) {
      const issues = fieldErrors(error);
      setErrors(issues);
      // Some messages belong to the whole form, such as "end date must be after start date".
      const others = Object.entries(issues)
        .filter(([name]) => !fields.some((field) => field.name === name))
        .map(([, message]) => message);
      setFailure([errorMessage(error), ...others].join('. '));
      setBusy(false);
    }
  }

  return (
    <form onSubmit={submit} noValidate aria-label={title} className="rounded-xl border border-slate-200 bg-white p-5">
      <h2 className="mb-3 font-semibold text-navy">{title}</h2>
      {failure && (
        <div className="mb-3">
          <Alert>{failure}</Alert>
        </div>
      )}
      <div className="grid gap-3 sm:grid-cols-2">
        {fields.map(({ name, label, required, options, ...input }) => {
          const props = {
            key: name,
            name,
            label: required ? label : `${label} (optional)`,
            value: values[name],
            error: errors[name],
            onChange: (event) => setValues((current) => ({ ...current, [name]: event.target.value })),
          };
          return options ? (
            <SelectField {...props} key={name} options={options} />
          ) : (
            <TextField {...props} key={name} {...input} />
          );
        })}
      </div>
      <div className="mt-4 flex flex-wrap gap-2">
        <Button type="submit" busy={busy}>
          {submitLabel}
        </Button>
        {onCancel && <SecondaryButton onClick={onCancel}>Cancel</SecondaryButton>}
      </div>
    </form>
  );
}
