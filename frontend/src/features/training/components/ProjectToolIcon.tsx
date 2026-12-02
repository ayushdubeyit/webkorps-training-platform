const projectToolIcons: Record<string, string> = {
  'microsoft-teams': 'microsoft-teams.svg',
  'microsoft-outlook': 'microsoft-outlook.svg',
  slack: 'slack.svg',
  zoom: 'zoom.svg',
  'google-meet': 'googlemeet.svg',
  jira: 'jira.svg',
  trello: 'trello.svg',
  asana: 'asana.svg',
  'microsoft-planner': 'microsoft-planner.svg',
  confluence: 'confluence.svg',
  sharepoint: 'sharepoint.svg',
  'google-drive': 'googledrive.svg',
  github: 'github.svg',
  gitlab: 'gitlab.svg',
  'azure-devops': 'azuredevops.svg',
  teamviewer: 'teamviewer.svg',
  anydesk: 'anydesk.svg',
}

interface ProjectToolIconProps {
  toolId: string
  toolName: string
}

export function ProjectToolIcon({ toolId, toolName }: ProjectToolIconProps) {
  const iconFile = projectToolIcons[toolId]
  if (iconFile) {
    return <img src={`/project-tool-icons/${iconFile}`} alt="" aria-hidden="true" className="size-7 shrink-0 object-contain" loading="lazy" decoding="async" />
  }

  const fallback = toolId === 'remote-captain' ? 'RC' : toolId === 'remotepc' ? 'RP' : toolName.slice(0, 2).toUpperCase()
  return <span role="img" aria-label={`${toolName} logo unavailable; initials shown`} className="flex size-7 shrink-0 items-center justify-center rounded-md bg-slate-100 text-[10px] font-bold tracking-tight text-slate-600">{fallback}</span>
}
