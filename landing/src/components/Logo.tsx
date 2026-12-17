export function SocialBazarLogo({ className = "h-9 w-9" }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 40 40"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-label="Social Bazar logo"
    >
      <rect width="40" height="40" rx="10" fill="#EA580C" />
      <path
        d="M11 16.5L13.5 11H26.5L29 16.5C29 18.433 27.433 20 25.5 20C23.567 20 22 18.433 22 16.5C22 18.433 20.433 20 18.5 20C16.567 20 15 18.433 15 16.5C15 18.433 13.433 20 11.5 20"
        stroke="#FFFFFF"
        strokeWidth="2.2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M13 20V27.5C13 28.6046 13.8954 29.5 15 29.5H25C26.1046 29.5 27 28.6046 27 27.5V20"
        stroke="#FFFFFF"
        strokeWidth="2.2"
        strokeLinecap="round"
      />
      <circle cx="29" cy="29" r="7" fill="#0F766E" stroke="#FFFFFF" strokeWidth="2" />
      <path
        d="M26.2 29L28.1 30.9L31.9 27.1"
        stroke="#FFFFFF"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}
