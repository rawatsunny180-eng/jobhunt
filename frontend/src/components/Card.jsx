export default function Card({ as: Tag = 'div', className = '', ...props }) {
  return <Tag className={`rounded-card border border-border bg-surface p-5 shadow-[0_1px_2px_rgb(0_0_0/0.3)] sm:p-6 ${className}`} {...props} />
}
