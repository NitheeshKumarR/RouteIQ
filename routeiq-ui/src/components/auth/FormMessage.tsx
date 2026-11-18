type FormMessageProps = {
  message: string
  tone?: 'error' | 'success'
}

export function FormMessage({ message, tone = 'error' }: FormMessageProps) {
  return (
    <div className={`form-message form-message-${tone}`} role={tone === 'error' ? 'alert' : 'status'}>
      {message}
    </div>
  )
}
