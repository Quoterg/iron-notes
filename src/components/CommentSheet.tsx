// The workout comment of a day (how it felt, sleep, anything).
import { useEffect, useRef, useState } from 'preact/hooks';
import { getComment } from '../lib/db';
import { t } from '../lib/i18n';
import { saveComment, toast } from '../state';
import { dayLabel } from '../app';
import { Sheet } from './Sheet';

export default function CommentSheet({ date }: { date: string }) {
  const [text, setText] = useState<string | null>(null);
  useEffect(() => {
    void getComment(date).then((c) => {
      stored.current = c ?? '';
      setText(stored.current);
    });
  }, [date]);
  // Leaving in any way keeps what was typed (Save and Delete have stored it already).
  const stored = useRef<string | null>(null);
  const typed = useRef(text);
  typed.current = text;
  useEffect(
    () => () => {
      const before = stored.current;
      const now = typed.current;
      if (before == null || now == null || now.trim() === before.trim()) return;
      void saveComment(date, now).then(() => toast(t('commentSaved'), { label: t('undo'), run: () => void saveComment(date, before) }));
    },
    [date],
  );
  async function done(value: string) {
    await saveComment(date, value);
    stored.current = typed.current = value;
    history.back();
  }

  return (
    <Sheet title={`${t('workoutComment')} · ${dayLabel(date)}`}>
      <form
        class="pad form"
        onSubmit={async (e) => {
          e.preventDefault();
          await done(text ?? '');
        }}
      >
        <label>
          {t('comment')}
          <textarea value={text ?? ''} disabled={text == null} onInput={(e) => setText(e.currentTarget.value)} autoFocus />
        </label>
        <div class="actions">
          <button type="submit" class="btn primary" disabled={text == null}>
            {t('save')}
          </button>
          {text && (
            <button
              type="button"
              class="btn danger"
              onClick={() => {
                setText('');
                void done('');
              }}
            >
              {t('delete')}
            </button>
          )}
        </div>
      </form>
    </Sheet>
  );
}
