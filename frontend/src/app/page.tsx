"use client";

import { useEffect, useMemo, useState } from "react";
import AuthScreen, { type AuthUser } from "./components/AuthScreen";

type ApiJob = {
  id: number;
  title: string;
  companyName: string;
  location: string | null;
  workType: string | null;
  employmentType: string | null;
  experienceLevel: string | null;
  requiredSkills: string | null;
  sourceName: string | null;
  sourceUrl: string;
  salaryMin: number | null;
  salaryMax: number | null;
  postedDate: string | null;
  status: string | null;
};

type ApiSavedJob = {
  id: number;
  job: ApiJob;
};

type ApiApplication = {
  id: number;
  job: ApiJob;
  status: string;
  notes: string | null;
};
type DiscoveredJob = {
  title: string;
  company: string;
  location: string;
  applicationUrl: string;
  experienceEligibility: string;
};

type DiscoveryCompany = {
  boardToken: string;
  status: string;
  jobsFound: number;
  message: string;
};

type DiscoveryReport = {
  jobs: DiscoveredJob[];
  companies: DiscoveryCompany[];
};

type Job = {
  id: number;
  title: string;
  company: string;
  location: string;
  type: string;
  employmentType: string;
  experience: string;
  skills: string[];
  source: string;
  sourceUrl: string;
  salary: string;
  posted: string;
  status: string;
};

const API_URL = "/api/proxy/jobs";
const SAVED_API_URL = "/api/proxy/saved-jobs";
const APPLICATIONS_API_URL = "/api/proxy/applications";
const DISCOVERY_API_URL = "/api/proxy/discovery/greenhouse/registered";
const DISCOVERY_IMPORT_API_URL = "/api/proxy/discovery/greenhouse/registered/import";
const navItems = [
  { name: "Overview", icon: "\u25C9" },
  { name: "Find Jobs", icon: "\u2315" },
  { name: "Saved Jobs", icon: "\u2661" },
  { name: "Applications", icon: "\u25A4" },
];
function formatSalary(min: number | null, max: number | null) {
  if (min == null && max == null) return "Not disclosed";

  const rupee = "\u20B9";

  if (min != null && max != null) {
    return `${rupee}${min.toLocaleString("en-IN")} - ${rupee}${max.toLocaleString("en-IN")}`;
  }

  const amount = min ?? max;
  return `${rupee}${amount!.toLocaleString("en-IN")}`;
}

function formatExperience(value: string | null) {
  if (!value) return "Not specified";

  switch (value.toUpperCase()) {
    case "ELIGIBLE":
      return "Fresher eligible";
    case "UNCLEAR":
      return "Needs manual review";
    case "NOT_ELIGIBLE":
      return "Not fresher eligible";
    default:
      return value;
  }
}

export default function Home() {
  const [activeNav, setActiveNav] = useState("Overview");
  const [search, setSearch] = useState("");
  const [location, setLocation] = useState("All locations");
  const [workType, setWorkType] = useState("All work modes");
const [employmentType, setEmploymentType] = useState("All employment types");
  const [saved, setSaved] = useState<number[]>([]);
  const [applied, setApplied] = useState<number[]>([]);
  const [applicationRecords, setApplicationRecords] = useState<ApiApplication[]>([]);
  const [notesDrafts, setNotesDrafts] = useState<Record<number, string>>({});
  const [jobs, setJobs] = useState<Job[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [liveJobs, setLiveJobs] = useState<DiscoveredJob[]>([]);
  const [liveCompanies, setLiveCompanies] = useState<DiscoveryCompany[]>([]);
  const [liveLoading, setLiveLoading] = useState(true);
  const [liveError, setLiveError] = useState("");
  const [refreshing, setRefreshing] = useState(false);
  const [refreshMessage, setRefreshMessage] = useState("");
  const [user, setUser] = useState<AuthUser | null>(null);
  const [authLoading, setAuthLoading] = useState(true);
  const [authError, setAuthError] = useState("");

  useEffect(() => {
    let active = true;

    async function restoreSession() {
      try {
        const response = await fetch("/api/auth/me", {
          cache: "no-store",
        });

        if (!active) return;

        if (response.status === 401) {
          setUser(null);
          return;
        }

        if (!response.ok) {
          throw new Error(`Session verification returned ${response.status}`);
        }

        const currentUser: AuthUser = await response.json();

        if (active) {
          setUser(currentUser);
          setAuthError("");
        }
      } catch (err) {
        console.error("Session restoration failed:", err);

        if (active) {
          setAuthError(
            "Unable to verify your session. Please check that the backend is running."
          );
        }
      } finally {
        if (active) {
          setAuthLoading(false);
        }
      }
    }

    restoreSession();

    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    if (!user) return;

    async function fetchJobs() {
      try {
        setLoading(true);
        setError("");

        const response = await fetch(API_URL);

        if (!response.ok) {
          throw new Error(`Backend returned ${response.status}`);
        }

        const data: ApiJob[] = await response.json();

        const formattedJobs: Job[] = data
  .filter(
    (job) =>
      job.sourceName !== "JobBridge Test" &&
      job.sourceUrl !== "https://example.com/jobbridge-test-listing"
  )
  .map((job) => ({
          id: job.id,
          title: job.title,
          company: job.companyName,
          location: job.location || "Not specified",
          type: job.workType || "Not specified",
          employmentType: job.employmentType || "Not specified",
          experience: formatExperience(job.experienceLevel),
          skills: job.requiredSkills
            ? job.requiredSkills.split(",").map((skill) => skill.trim()).filter(Boolean)
            : [],
          source: job.sourceName || "Unknown source",
          sourceUrl: job.sourceUrl,
          salary: formatSalary(job.salaryMin, job.salaryMax),
          posted: job.postedDate || "Date not specified",
          status: job.status || "UNVERIFIED",
        }));

        setJobs(formattedJobs);

        const savedResponse = await fetch(SAVED_API_URL);

        if (!savedResponse.ok) {
          throw new Error(`Saved jobs API returned ${savedResponse.status}`);
        }

        const savedData: ApiSavedJob[] = await savedResponse.json();
        setSaved(savedData.map((item) => item.job.id));

        const applicationsResponse = await fetch(APPLICATIONS_API_URL);

        if (!applicationsResponse.ok) {
          throw new Error(`Applications API returned ${applicationsResponse.status}`);
        }

        const applicationsData: ApiApplication[] = await applicationsResponse.json();
        setApplicationRecords(applicationsData);
        setApplied(applicationsData.map((item) => item.job.id));
      } catch (err) {
        console.error("Job fetching failed:", err);
        setError("Unable to connect to the backend. Please check that Spring Boot is running.");
      } finally {
        setLoading(false);
      }
    }

    fetchJobs();
  }, [user]);

  useEffect(() => {
  if (!user) return;

  let active = true;

  async function fetchLiveJobs() {
    try {
      setLiveLoading(true);
      setLiveError("");

      const response = await fetch(DISCOVERY_API_URL);

      if (!response.ok) {
        throw new Error(`Discovery API returned ${response.status}`);
      }

      const report: DiscoveryReport = await response.json();

      if (!active) return;

      setLiveJobs(report.jobs || []);
      setLiveCompanies(report.companies || []);
    } catch (err) {
      console.error("Live discovery failed:", err);

      if (active) {
        setLiveError("Unable to fetch live employer listings.");
      }
    } finally {
      if (active) {
        setLiveLoading(false);
      }
    }
  }

  fetchLiveJobs();

  return () => {
    active = false;
  };
}, [user]);
  const filteredJobs = useMemo(() => {
    return jobs.filter((job) => {
      const term = search.toLowerCase();

      const matchesSearch =
        job.title.toLowerCase().includes(term) ||
        job.company.toLowerCase().includes(term) ||
        job.skills.some((skill) => skill.toLowerCase().includes(term));

      const matchesLocation =
        location === "All locations" || job.location === location;

      const matchesType =
        workType === "All work modes" || job.type === workType;

      const matchesEmploymentType =
        employmentType === "All employment types" ||
        job.employmentType === employmentType;

      const matchesNav =
        activeNav === "Saved Jobs"
          ? saved.includes(job.id)
          : activeNav === "Applications"
          ? applied.includes(job.id)
          : true;

      return matchesSearch && matchesLocation && matchesType && matchesEmploymentType && matchesNav;
    });
  }, [jobs, search, location, workType, employmentType, activeNav, saved, applied]);
    const unimportedLiveJobs = useMemo(() => {
    const importedUrls = new Set(
      jobs.map((job) => job.sourceUrl.trim().toLowerCase())
    );

    return liveJobs.filter(
      (job) =>
        !importedUrls.has(job.applicationUrl.trim().toLowerCase())
    );
  }, [liveJobs, jobs]);

  async function refreshJobs() {
    if (refreshing) return;

    try {
      setRefreshing(true);
      setRefreshMessage("");
      setLiveError("");

      // 1. Discover and import new employer listings.
      const importResponse = await fetch(DISCOVERY_IMPORT_API_URL, {
        method: "POST",
      });

      if (!importResponse.ok) {
        throw new Error(`Import API returned ${importResponse.status}`);
      }

      const importResult = await importResponse.json();

      // 2. Fetch updated database jobs and live discovery results.
      const [jobsResponse, discoveryResponse] = await Promise.all([
        fetch(API_URL),
        fetch(DISCOVERY_API_URL),
      ]);

      if (!jobsResponse.ok || !discoveryResponse.ok) {
        throw new Error("Unable to reload job listings.");
      }

      const [jobData, discoveryReport]: [
        ApiJob[],
        DiscoveryReport
      ] = await Promise.all([
        jobsResponse.json(),
        discoveryResponse.json(),
      ]);

      // 3. Update database jobs, excluding the synthetic test record.
      const formattedJobs: Job[] = jobData
        .filter(
          (job) =>
            job.sourceName !== "JobBridge Test" &&
            job.sourceUrl !== "https://example.com/jobbridge-test-listing"
        )
        .map((job) => ({
          id: job.id,
          title: job.title,
          company: job.companyName,
          location: job.location || "Not specified",
          type: job.workType || "Not specified",
          employmentType: job.employmentType || "Not specified",
          experience: formatExperience(job.experienceLevel),
          skills: job.requiredSkills
            ? job.requiredSkills.split(",").map((skill) => skill.trim()).filter(Boolean)
            : [],
          source: job.sourceName || "Unknown source",
          sourceUrl: job.sourceUrl,
          salary: formatSalary(job.salaryMin, job.salaryMax),
          posted: job.postedDate || "Date not specified",
          status: job.status || "UNVERIFIED",
        }));

      setJobs(formattedJobs);
      setLiveJobs(discoveryReport.jobs || []);
      setLiveCompanies(discoveryReport.companies || []);

      setRefreshMessage(
        `Refresh complete! ${importResult.imported} new jobs imported, ${importResult.duplicatesSkipped} duplicates skipped.`
      );

    } catch (err) {
      console.error("Job refresh failed:", err);
      setRefreshMessage("Unable to refresh jobs. Please check the backend.");
    } finally {
      setRefreshing(false);
    }
  }

  async function toggleSaved(id: number) {
    const isSaved = saved.includes(id);

    try {
      const response = await fetch(`${SAVED_API_URL}/${id}`, {
        method: isSaved ? "DELETE" : "POST",
      });

      if (!response.ok) {
        throw new Error(`Saved jobs API returned ${response.status}`);
      }

      setSaved((old) =>
        isSaved ? old.filter((x) => x !== id) : [...old, id]
      );
    } catch (err) {
      console.error("Updating saved job failed:", err);
      alert("Unable to update saved job. Please check the backend connection.");
    }
  }

  async function markApplied(id: number) {
    if (applied.includes(id)) return;

    try {
      const response = await fetch(`${APPLICATIONS_API_URL}/${id}`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
      });

      if (!response.ok) {
        throw new Error(`Applications API returned ${response.status}`);
      }

      const createdApplication: ApiApplication = await response.json();

      setApplicationRecords((old) => [
        ...old.filter((item) => item.id !== createdApplication.id),
        createdApplication,
      ]);

      setApplied((old) =>
        old.includes(id) ? old : [...old, id]
      );

    } catch (err) {
      console.error("Tracking application failed:", err);
      alert("Unable to track application. Please check the backend connection.");
    }
  }
  async function updateApplicationStatus(jobId: number, status: string) {
    const application = applicationRecords.find(
      (item) => item.job.id === jobId
    );

    if (!application) return;

    try {
      const response = await fetch(
        `${APPLICATIONS_API_URL}/${application.id}`,
        {
          method: "PUT",
          headers: {
            "Content-Type": "application/json",
          },
          body: JSON.stringify({ status }),
        }
      );

      if (!response.ok) {
        throw new Error(`Status update returned ${response.status}`);
      }

      const updatedApplication: ApiApplication = await response.json();

      setApplicationRecords((old) =>
        old.map((item) =>
          item.id === updatedApplication.id ? updatedApplication : item
        )
      );
    } catch (err) {
      console.error("Updating application status failed:", err);
      alert("Unable to update application status. Please check the backend.");
    }
  }

  async function saveApplicationNotes(jobId: number) {
    const application = applicationRecords.find(
      (item) => item.job.id === jobId
    );

    if (!application) return;

    const notes = notesDrafts[jobId] ?? application.notes ?? "";

    try {
      const response = await fetch(
        `${APPLICATIONS_API_URL}/${application.id}`,
        {
          method: "PUT",
          headers: {
            "Content-Type": "application/json",
          },
          body: JSON.stringify({ notes }),
        }
      );

      if (!response.ok) {
        throw new Error(`Notes update returned ${response.status}`);
      }

      const updatedApplication: ApiApplication = await response.json();

      setApplicationRecords((old) =>
        old.map((item) =>
          item.id === updatedApplication.id ? updatedApplication : item
        )
      );

      alert("Application notes saved successfully!");
    } catch (err) {
      console.error("Saving application notes failed:", err);
      alert("Unable to save notes. Please check the backend.");
    }
  }

  async function handleLogout() {
    try {
      const response = await fetch("/api/auth/logout", {
        method: "POST",
        credentials: "same-origin",
      });

      if (!response.ok) {
        throw new Error(`Logout returned ${response.status}`);
      }

      setUser(null);
      setSaved([]);
      setApplied([]);
      setApplicationRecords([]);
      setNotesDrafts({});
      setAuthError("");
    } catch (err) {
      console.error("Logout failed:", err);
      alert("Unable to sign out. Please try again.");
    }
  }

  if (authLoading) {
    return (
      <main className="flex min-h-screen items-center justify-center bg-[#f7f8fc]">
        <div className="rounded-2xl border border-slate-200 bg-white px-8 py-6 text-center shadow-sm">
          <div className="font-bold text-indigo-700">JobBridge AI</div>
          <p className="mt-3 text-sm text-slate-500">
            Checking your secure session...
          </p>
        </div>
      </main>
    );
  }

  if (authError) {
    return (
      <main className="flex min-h-screen items-center justify-center bg-[#f7f8fc] px-5">
        <div className="max-w-md rounded-2xl border border-red-200 bg-white p-8 text-center">
          <h1 className="text-lg font-bold text-slate-900">
            Session verification failed
          </h1>
          <p className="mt-3 text-sm text-slate-500">{authError}</p>
          <button
            type="button"
            onClick={() => window.location.reload()}
            className="mt-5 rounded-xl bg-indigo-600 px-5 py-3 text-sm font-semibold text-white"
          >
            Retry
          </button>
        </div>
      </main>
    );
  }

  if (!user) {
    return (
      <AuthScreen
        onAuthenticated={(authenticatedUser) => setUser(authenticatedUser)}
      />
    );
  }

  return (
    <main className="min-h-screen bg-[#f7f8fc] text-slate-900">
      <div className="flex min-h-screen">

        <aside className="hidden w-64 shrink-0 border-r border-slate-200 bg-white p-6 md:block">
          <div className="mb-12">
            <div className="flex items-center gap-2 text-2xl font-bold text-indigo-700">
              <span className="rounded-xl bg-indigo-600 px-3 py-2 text-white">J</span>
              JobBridge <span className="text-indigo-500">AI</span>
            </div>
            <p className="mt-2 text-xs text-slate-400">YOUR PERSONAL CAREER HUB</p>
          </div>

          <p className="mb-4 text-xs font-semibold uppercase tracking-wider text-slate-400">
            Workspace
          </p>

          <nav className="space-y-2">
            {navItems.map((item) => (
              <button
                key={item.name}
                onClick={() => setActiveNav(item.name)}
                className={`flex w-full items-center gap-3 rounded-xl px-4 py-3 text-left text-sm font-medium transition ${
                  activeNav === item.name
                    ? "bg-indigo-50 text-indigo-700"
                    : "text-slate-500 hover:bg-slate-50"
                }`}
              >
                <span className="flex h-7 w-7 shrink-0 items-center justify-center text-xl">
  {item.icon}
</span>

<span className="flex-1 whitespace-nowrap">
  {item.name}
</span>
                {item.name === "Saved Jobs" && saved.length > 0 && (
                  <span className="ml-auto rounded-full bg-indigo-100 px-2 text-xs">
                    {saved.length}
                  </span>
                )}
              </button>
            ))}
          </nav>

          <div className="mt-12 rounded-2xl bg-indigo-50 p-4">
            <p className="font-semibold text-indigo-800">Your next opportunity</p>
            <p className="mt-2 text-xs leading-5 text-indigo-600">
              Discover, organise and track your job search in one place.
            </p>
          </div>
        </aside>

        <section className="min-w-0 flex-1">
          <header className="flex items-center justify-between border-b border-slate-200 bg-white px-5 py-5 md:px-10">
            <div>
              <h1 className="text-xl font-bold">Job Dashboard</h1>
              <p className="mt-1 text-xs text-slate-500">
                Your personal job discovery workspace
              </p>
            </div>
            <div className="flex flex-wrap items-center justify-end gap-3">
              <div className="rounded-full bg-indigo-50 px-4 py-2 text-sm font-semibold text-indigo-700">
                India {"\u00B7"} Fresher
              </div>

              <div className="flex max-w-full items-center gap-3 rounded-full border border-slate-200 bg-white px-3 py-2">
                <span
                  className="max-w-40 truncate text-xs font-medium text-slate-600"
                  title={user.email}
                >
                  {user.email}
                </span>

                <button
                  type="button"
                  onClick={handleLogout}
                  className="whitespace-nowrap rounded-full bg-slate-100 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-200"
                >
                  Sign out
                </button>
              </div>
            </div>
          </header>

          <div className="mx-auto max-w-7xl space-y-8 p-5 md:p-10">

            <div>
              <p className="text-sm font-medium text-indigo-600">
                YOUR CAREER JOURNEY STARTS HERE
              </p>
              <h2 className="mt-2 text-3xl font-bold tracking-tight md:text-4xl">
                Find your next opportunity.
              </h2>
              <p className="mt-3 text-slate-500">
                Discover fresher jobs, organise applications and move forward.
              </p>
            </div>

            <div className="grid gap-4 sm:grid-cols-3">
              <div className="rounded-2xl border border-slate-200 bg-white p-5">
                <p className="text-sm text-slate-500">Available jobs</p>
                <p className="mt-2 text-3xl font-bold">{jobs.length.toString().padStart(2, "0")}</p>
                <p className="mt-2 text-xs text-slate-400">Loaded from database</p>
              </div>
              <div className="rounded-2xl border border-slate-200 bg-white p-5">
                <p className="text-sm text-slate-500">Saved jobs</p>
                <p className="mt-2 text-3xl font-bold">{saved.length}</p>
                <p className="mt-2 text-xs text-slate-400">Your shortlist</p>
              </div>
              <div className="rounded-2xl border border-slate-200 bg-white p-5">
                <p className="text-sm text-slate-500">Applications tracked</p>
                <p className="mt-2 text-3xl font-bold">{applied.length}</p>
                <p className="mt-2 text-xs text-slate-400">Marked by you</p>
              </div>
            </div>

            {activeNav === "Applications" && (
              <div className="space-y-4">
                <div>
                  <h3 className="text-lg font-bold">Application pipeline</h3>
                  <p className="mt-1 text-sm text-slate-500">
                    Track your progress across every application.
                  </p>
                </div>

                <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-5">
                  {[
                    { label: "Applied", value: "APPLIED" },
                    { label: "Assessment", value: "ASSESSMENT" },
                    { label: "Interview", value: "INTERVIEW" },
                    { label: "Offer", value: "OFFER" },
                    { label: "Rejected", value: "REJECTED" },
                  ].map((stage) => (
                    <div
                      key={stage.value}
                      className="rounded-2xl border border-slate-200 bg-white p-4"
                    >
                      <p className="text-sm text-slate-500">{stage.label}</p>
                      <p className="mt-2 text-2xl font-bold">
                        {
                          applicationRecords.filter(
                            (item) => item.status === stage.value
                          ).length
                        }
                      </p>
                    </div>
                  ))}
                </div>
              </div>
            )}

            <div className="rounded-2xl border border-slate-200 bg-white p-5 md:p-6">
              <h3 className="mb-4 font-bold">Discover opportunities</h3>

              <div className="grid gap-3 md:grid-cols-3">
                <input
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  placeholder="Search job, company or skill..."
                  className="rounded-xl border border-slate-200 px-4 py-3 text-sm outline-none focus:border-indigo-500"
                />

                <select
                  value={location}
                  onChange={(e) => setLocation(e.target.value)}
                  className="rounded-xl border border-slate-200 px-4 py-3 text-sm outline-none"
                >
                  <option>All locations</option>
                  {[
                    "Hyderabad", "Bengaluru", "Chennai", "Pune",
                    "Mumbai", "Delhi NCR", "Noida", "Gurugram",
                    "Kolkata", "Ahmedabad", "Kochi", "Coimbatore",
                    "Visakhapatnam", "Vijayawada", "Warangal",
                    "Remote - India", "Other locations"
                  ].map((item) => (
                    <option key={item}>{item}</option>
                  ))}
                  {[...new Set(jobs.map((job) => job.location).filter(Boolean))]
                    .filter((item) => ![
                      "Hyderabad", "Bengaluru", "Chennai", "Pune",
                      "Mumbai", "Delhi NCR", "Noida", "Gurugram",
                      "Kolkata", "Ahmedabad", "Kochi", "Coimbatore",
                      "Visakhapatnam", "Vijayawada", "Warangal",
                      "Remote - India", "Other locations"
                    ].includes(item!))
                    .map((item) => <option key={item!}>{item}</option>)}
                </select>

                <select
                  value={workType}
                  onChange={(e) => setWorkType(e.target.value)}
                  className="rounded-xl border border-slate-200 px-4 py-3 text-sm outline-none"
                >
                  <option>All work modes</option>
                  {["Remote", "Hybrid", "On-site"]
                    .map((item) => <option key={item}>{item}</option>)}
                  {[...new Set(jobs.map((job) => job.type).filter(Boolean))]
                    .filter((item) => !["Remote", "Hybrid", "On-site"].includes(item))
                    .map((item) => <option key={item}>{item}</option>)}
                </select>

                <select
                  value={employmentType}
                  onChange={(e) => setEmploymentType(e.target.value)}
                  className="rounded-xl border border-slate-200 px-4 py-3 text-sm outline-none"
                >
                  <option>All employment types</option>
                  {["Full-time", "Internship", "Part-time", "Contract", "Freelance"]
                    .map((item) => <option key={item}>{item}</option>)}
                  {[...new Set(jobs.map((job) => job.employmentType).filter(Boolean))]
                    .filter((item) => !["Full-time", "Internship", "Part-time", "Contract", "Freelance"].includes(item))
                    .map((item) => <option key={item}>{item}</option>)}
                </select>
              </div>
            </div>
            {activeNav !== "Saved Jobs" && activeNav !== "Applications" && (
  <section className="space-y-4">
    <div className="flex flex-wrap items-start justify-between gap-3">
  <div>
    <h3 className="text-xl font-bold">Live discovered jobs</h3>
    <p className="mt-1 text-sm text-slate-500">
      Listings fetched from registered employer career boards.
    </p>

    {refreshMessage && (
      <p className="mt-2 text-sm text-indigo-600" role="status">
        {refreshMessage}
      </p>
    )}
  </div>

    {user?.role === "ADMIN" && (
<button
    type="button"
    onClick={refreshJobs}
    disabled={refreshing || liveLoading}
    className="rounded-xl bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-60"
  >
    {refreshing ? "Refreshing..." : "↻ Refresh Jobs"}
  </button>
  )}
</div>

    {liveLoading && (
      <div className="rounded-2xl border bg-white p-6 text-center text-slate-500">
        Checking employer career boards...
      </div>
    )}

    {liveError && (
      <div className="rounded-2xl border border-red-200 bg-white p-6 text-red-600">
        {liveError}
      </div>
    )}

    {!liveLoading && !liveError && (
      <>
        <div className="flex flex-wrap gap-2">
          {liveCompanies.map((company) => (
            <span
              key={company.boardToken}
              className="rounded-lg bg-slate-100 px-3 py-2 text-xs text-slate-600"
            >
              {company.boardToken}: {company.status} · {company.jobsFound} matching
            </span>
          ))}
        </div>

        {unimportedLiveJobs.length > 0 ? (
          <div className="grid gap-4 lg:grid-cols-2">
            {unimportedLiveJobs.map((job) => (
              <article
                key={job.applicationUrl}
                className="rounded-2xl border border-indigo-100 bg-white p-5 hover:shadow-md"
              >
                <h4 className="font-bold">{job.title}</h4>

                <p className="mt-1 text-sm text-slate-500">
                  {job.company} · {job.location}
                </p>

                <p className="mt-4 text-xs font-medium text-amber-700">
                  Fresher eligibility:{" "}
                  {job.experienceEligibility === "ELIGIBLE"
                    ? "Eligible"
                    : job.experienceEligibility === "UNCLEAR"
                    ? "Needs manual review"
                    : "Not eligible"}
                </p>

                <div className="mt-5 border-t border-slate-100 pt-4">
                  <p className="text-xs text-slate-400">
                    Source: Greenhouse employer career board
                  </p>

                  <a
                    href={job.applicationUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="mt-3 inline-block text-sm font-semibold text-indigo-600 hover:underline"
                  >
                    View original listing ↗
                  </a>
                </div>
              </article>
            ))}
          </div>
        ) : (
          <div className="rounded-2xl border border-dashed bg-white p-8 text-center">
            All matching discovered listings are already available under Recommended Opportunities.
          </div>
        )}
      </>
    )}
  </section>
)}

            <div>
              <div className="mb-5 flex items-center justify-between">
                <div>
                  <h3 className="text-xl font-bold">
                    {activeNav === "Saved Jobs"
                      ? "Your saved jobs"
                      : activeNav === "Applications"
                      ? "Tracked applications"
                      : "Recommended opportunities"}
                  </h3>
                  <p className="mt-1 text-sm text-slate-500">
                    {loading ? "Loading jobs..." : `${filteredJobs.length} matching opportunities`}
                  </p>
                </div>
                <button
                  onClick={() => {
                    setSearch("");
                    setLocation("All locations");
                    setWorkType("All work modes");
                    setEmploymentType("All employment types");
                    setActiveNav("Overview");
                  }}
                  className="text-sm font-semibold text-indigo-600"
                >
                  Reset filters
                </button>
              </div>

              {loading && (
                <div className="rounded-2xl border border-slate-200 bg-white p-10 text-center text-slate-500">
                  Loading jobs from JobBridge AI...
                </div>
              )}

              {!loading && error && (
                <div className="rounded-2xl border border-red-200 bg-white p-10 text-center">
                  <p className="font-semibold text-red-600">Backend connection failed</p>
                  <p className="mt-2 text-sm text-slate-500">{error}</p>
                </div>
              )}

              {!loading && !error && (
                <div className="grid gap-4 lg:grid-cols-2">
                  {filteredJobs.map((job) => (
                    <article
                      key={job.id}
                      className="rounded-2xl border border-slate-200 bg-white p-5 transition hover:border-indigo-300 hover:shadow-md"
                    >
                      <div className="flex items-start justify-between gap-3">
                        <div className="flex items-center gap-3">
                          <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-indigo-50 text-xl font-bold text-indigo-700">
                            {job.company[0]}
                          </div>
                          <div>
                            <h4 className="font-bold">{job.title}</h4>
                            <p className="mt-1 text-sm text-slate-500">
                              {job.company}
                            </p>
                          </div>
                        </div>
                        <button
                          onClick={() => toggleSaved(job.id)}
                          aria-label="Save job"
                          className={`rounded-lg px-3 py-2 text-xl ${
                            saved.includes(job.id)
                              ? "bg-indigo-50 text-indigo-700"
                              : "bg-slate-50 text-slate-400"
                          }`}
                        >
                          {saved.includes(job.id) ? "\u2665" : "\u2661"}
                        </button>
                      </div>

                      <div className="mt-5 flex flex-wrap gap-2">
                        {[job.location, job.type, job.experience].map((tag) => (
                          <span
                            key={tag}
                            className="rounded-lg bg-slate-100 px-3 py-1.5 text-xs font-medium text-slate-600"
                          >
                            {tag}
                          </span>
                        ))}
                      </div>

                      <div className="mt-4 flex flex-wrap gap-2">
                        {job.skills.map((skill) => (
                          <span
                            key={skill}
                            className="rounded-md border border-indigo-100 px-2 py-1 text-xs text-indigo-700"
                          >
                            {skill}
                          </span>
                        ))}
                      </div>

                      <div className="mt-5 flex items-center justify-between border-t border-slate-100 pt-4">
                        <div>
                          <p className="text-xs text-slate-400">{job.source}</p>
                          <p className="mt-1 text-xs font-medium text-slate-600">
                            {job.salary}
                          </p>
                          <p className="mt-1 text-xs text-amber-600">
                            {job.posted} {"\u00B7"} {job.status}
                          </p>
                        </div>
                        <div className="flex flex-col items-end gap-2">
                          <a
                            href={job.sourceUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="text-xs font-semibold text-indigo-600 hover:underline"
                          >
                            View original listing {"\u2197"}
                          </a>
                          {activeNav === "Applications" && applied.includes(job.id) ? (
                            <div className="flex flex-col items-end gap-2">
                            <select
                              value={
                                applicationRecords.find((item) => item.job.id === job.id)?.status || "APPLIED"
                              }
                              onChange={(event) =>
                                updateApplicationStatus(job.id, event.target.value)
                              }
                              className="rounded-xl border border-slate-200 bg-white px-3 py-2.5 text-xs font-semibold text-slate-700 outline-none focus:border-indigo-500"
                            >
                              <option value="APPLIED">Applied</option>
                              <option value="ASSESSMENT">Assessment</option>
                              <option value="INTERVIEW">Interview</option>
                              <option value="OFFER">Offer</option>
                              <option value="REJECTED">Rejected</option>
                            </select>
                            <textarea
                              value={
                                notesDrafts[job.id] ??
                                applicationRecords.find((item) => item.job.id === job.id)?.notes ??
                                ""
                              }
                              onChange={(event) =>
                                setNotesDrafts((old) => ({
                                  ...old,
                                  [job.id]: event.target.value,
                                }))
                              }
                              placeholder="Add HR contact, interview date, assessment details or follow-up reminders..."
                              rows={3}
                              className="mt-2 w-72 rounded-xl border border-slate-200 bg-white p-3 text-xs text-slate-700 outline-none focus:border-indigo-500"
                            />
                            <button
                              onClick={() => saveApplicationNotes(job.id)}
                              className="rounded-xl bg-indigo-600 px-4 py-2 text-xs font-semibold text-white hover:bg-indigo-700"
                            >
                              Save Notes
                            </button>
                            </div>
                          ) : (
                            <button
                              onClick={() => markApplied(job.id)}
                              disabled={applied.includes(job.id)}
                              className="rounded-xl bg-indigo-600 px-4 py-2.5 text-xs font-semibold text-white hover:bg-indigo-700 disabled:bg-emerald-100 disabled:text-emerald-700"
                            >
                              {applied.includes(job.id) ? "Marked applied" : "Mark applied"}
                            </button>
                          )}
                        </div>
                      </div>
                    </article>
                  ))}
                </div>
              )}

              {!loading && !error && filteredJobs.length === 0 && (
                <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center">
                  <p className="font-semibold">No matching jobs found.</p>
                  <p className="mt-2 text-sm text-slate-500">
                    Add jobs to your database or change your filters.
                  </p>
                </div>
              )}
            </div>

            <footer className="border-t border-slate-200 py-5 text-center text-xs text-slate-400">
              JobBridge AI {"\u00B7"} Personal job discovery workspace {"\u00B7"} Database-powered listings
            </footer>
          </div>
        </section>
      </div>
    </main>
  );
}
