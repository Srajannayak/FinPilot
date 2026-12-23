/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{js,ts,jsx,tsx}"],
  theme: {
    extend: {
      fontFamily: {
        sans: ["Inter", "system-ui", "-apple-system", "sans-serif"],
      },
      colors: {
        fs: {
          primary: "#20A66A",
          dark: "#167A50",
          mint: "#E7F6EE",
          chat: "#E5F5EC",
          bg: "#FFFFFF",
          surface: "#F8FAF9",
          ink: "#171B1A",
          muted: "#7A858A",
          expense: "#C83D55",
          income: "#229B65",
          warning: "#FFF1BE",
          border: "#E5E9E7",
        },
      },
    },
  },
  plugins: [],
};
