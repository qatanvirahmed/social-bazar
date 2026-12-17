export type Locale = "en" | "bn";

export interface LandingCopy {
  nav: {
    features: string;
    howItWorks: string;
    deleteAccount: string;
    privacy: string;
    download: string;
  };
  hero: {
    badge: string;
    titleStart: string;
    titleAccent: string;
    subtitle: string;
    playStoreBtn: string;
    apkBtn: string;
    trustNote: string;
  };
  propsTitle: string;
  propsSubtitle: string;
  props: {
    unhidden: { title: string; body: string };
    proofs: { title: string; body: string };
    categories: { title: string; body: string };
    gamification: { title: string; body: string };
  };
  walkthroughTitle: string;
  walkthroughSubtitle: string;
  steps: {
    num: string;
    title: string;
    body: string;
  }[];
  cta: {
    title: string;
    body: string;
    button: string;
  };
  footer: {
    tagline: string;
    rights: string;
    deleteAccount: string;
    privacy: string;
    terms: string;
  };
}

export const COPY: Record<Locale, LandingCopy> = {
  en: {
    nav: {
      features: "Features",
      howItWorks: "How It Works",
      deleteAccount: "Delete Account",
      privacy: "Privacy",
      download: "Download App",
    },
    hero: {
      badge: "Independent F-Commerce Review Directory",
      titleStart: "Shop Facebook pages with ",
      titleAccent: "real, un-hidden reviews.",
      subtitle:
        "Social Bazar collects proof-backed customer experiences across Bangladesh's Facebook stores so sellers cannot hide, edit, or delete honest feedback.",
      playStoreBtn: "Get it on Google Play",
      apkBtn: "Download Android APK",
      trustNote: "Default English with instant Bengali switch inside the app.",
    },
    propsTitle: "Built to keep online shopping honest",
    propsSubtitle:
      "Every rating is weighted by proof verification so genuine orders count more than unconfirmed noise.",
    props: {
      unhidden: {
        title: "Un-hidden Reviews",
        body: "Sellers cannot erase negative ratings or block buyers from sharing bad delivery experiences.",
      },
      proofs: {
        title: "Verified Proofs",
        body: "Order screenshots are compressed to WebP with EXIF stripped and checked by moderators before boosting scores.",
      },
      categories: {
        title: "Micro-Categories",
        body: "Filter effortlessly through Category, Sub-category, and granular tags like Jamdani, COD, or Organic.",
      },
      gamification: {
        title: "Gamification",
        body: "Earn +50 pts for unique pages, +25 pts for verified reviews, level up from L1 to L5, and unlock badges.",
      },
    },
    walkthroughTitle: "How Social Bazar works",
    walkthroughSubtitle: "Three simple steps to verify a page before you send advance payment.",
    steps: [
      {
        num: "01",
        title: "Discover & Check Rating",
        body: "Search any Facebook page URL or browse micro-categories to inspect weighted ratings and recent complaints.",
      },
      {
        num: "02",
        title: "Upload Order Proof",
        body: "Share your honest experience with an optional order screenshot stored privately and auto-deleted after 180 days.",
      },
      {
        num: "03",
        title: "Earn Points & Badges",
        body: "Climb the community leaderboard as a Trusted Reviewer or Top Contributor by keeping the directory clean.",
      },
    ],
    cta: {
      title: "Ready to check before you order?",
      body: "Download Social Bazar on Android and browse verified F-commerce reviews in seconds.",
      button: "Download Android APK",
    },
    footer: {
      tagline: "Transparent, proof-backed discovery for Facebook commerce.",
      rights: "All rights reserved.",
      deleteAccount: "Account Deletion",
      privacy: "Privacy Policy",
      terms: "Terms of Service",
    },
  },
  bn: {
    nav: {
      features: "বৈশিষ্ট্য",
      howItWorks: "কিভাবে কাজ করে",
      deleteAccount: "অ্যাকাউন্ট মুছুন",
      privacy: "প্রাইভেসি",
      download: "অ্যাপ ডাউনলোড",
    },
    hero: {
      badge: "স্বাধীন এফ-কমার্স রিভিউ ডিরেক্টরি",
      titleStart: "ফেসবুক পেজ থেকে কেনাকাটা করুন ",
      titleAccent: "আসল ও আন-হিডেন রিভিউ দেখে।",
      subtitle:
        "সোশ্যাল বাজার বাংলাদেশের ফেসবুক পেজগুলোর প্রমাণ-ভিত্তিক ক্রেতা অভিজ্ঞতা সংরক্ষণ করে, যাতে কোনো বিক্রেতা সৎ রিভিউ লুকাতে বা মুছতে না পারে।",
      playStoreBtn: "Google Play থেকে নিন",
      apkBtn: "Android APK ডাউনলোড",
      trustNote: "ডিফল্ট ইংরেজি, সাথে অ্যাপের ভেতরেই বাংলায় পরিবর্তনের সুবিধা।",
    },
    propsTitle: "অনলাইন কেনাকাটায় স্বচ্ছতার জন্য তৈরি",
    propsSubtitle:
      "প্রতিটি রেটিং প্রুফ ভেরিফিকেশন অনুযায়ী হিসাব করা হয়, যাতে আসল অর্ডারের অভিজ্ঞতা বেশি গুরুত্ব পায়।",
    props: {
      unhidden: {
        title: "আন-হিডেন রিভিউ",
        body: "কোনো পেজ মালিক নেতিবাচক রিভিউ মুছতে বা ক্রেতার অভিজ্ঞতা লুকাতে পারবেন না।",
      },
      proofs: {
        title: "ভেরিফায়েড প্রুফ",
        body: "অর্ডার স্ক্রিনশট WebP ফরম্যাটে ও EXIF ডেটা ছাড়াই সংরক্ষণ করা হয় এবং মডারেটররা তা যাচাই করেন।",
      },
      categories: {
        title: "মাইক্রো-ক্যাটাগরি",
        body: "ক্যাটাগরি, সাব-ক্যাটাগরি ও ট্যাগ (যেমন: জামদানি, সিওডি, অর্গানিক) দিয়ে সহজেই পেজ খুঁজুন।",
      },
      gamification: {
        title: "গ্যামিফিকেশন",
        body: "নতুন পেজে +৫০ পয়েন্ট, ভেরিফায়েড রিভিউয়ে +২৫ পয়েন্ট অর্জন করে L1 থেকে L5 লেভেলে উঠুন।",
      },
    },
    walkthroughTitle: "সোশ্যাল বাজার যেভাবে কাজ করে",
    walkthroughSubtitle: "অ্যাডভান্স পেমেন্ট করার আগে তিনটি সহজ ধাপে পেজ যাচাই করুন।",
    steps: [
      {
        num: "01",
        title: "খুঁজুন ও রেটিং দেখুন",
        body: "যেকোনো ফেসবুক পেজ লিংক সার্চ করে ওয়েটেড রেটিং ও সাম্প্রতিক অভিযোগগুলো দেখে নিন।",
      },
      {
        num: "02",
        title: "অর্ডার প্রুফ দিন",
        body: "সৎ রিভিউয়ের সাথে অর্ডার স্ক্রিনশট দিন। প্রুফ ব্যক্তিগতভাবে সংরক্ষিত থাকে এবং ১৮০ দিন পর স্বয়ংক্রিয়ভাবে মুছে যায়।",
      },
      {
        num: "03",
        title: "পয়েন্ট ও ব্যাজ জিতুন",
        body: "নিয়মিত অবদান রেখে ট্রাস্টেড রিভিউয়ার ও টপ কন্ট্রিবিউটর ব্যাজ অর্জন করুন।",
      },
    ],
    cta: {
      title: "অর্ডারের আগে যাচাই করতে প্রস্তুত?",
      body: "Android-এ সোশ্যাল বাজার ডাউনলোড করুন এবং কয়েক সেকেন্ডেই যাচাইকৃত রিভিউ দেখুন।",
      button: "Android APK ডাউনলোড",
    },
    footer: {
      tagline: "ফেসবুক কমার্সের জন্য স্বচ্ছ ও প্রমাণ-ভিত্তিক রিভিউ প্ল্যাটফর্ম।",
      rights: "সর্বস্বত্ব সংরক্ষিত।",
      deleteAccount: "অ্যাকাউন্ট ডিলিট",
      privacy: "প্রাইভেসি পলিসি",
      terms: "ব্যবহারের শর্তাবলি",
    },
  },
};
