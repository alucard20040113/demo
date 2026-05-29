export function hasRenderableGraphData(data) {
  return Array.isArray(data?.nodes) && data.nodes.length > 0
    && Array.isArray(data?.links) && data.links.length > 0
}

export function resolveActiveGraphData({
  currentMode,
  qaGraphData,
  globalGraphData,
}) {
  if (currentMode === 'global') {
    return globalGraphData
  }

  return qaGraphData
}

export function shouldRenderGraph({
  currentMode,
  qaGraphReady,
  activeGraphData,
}) {
  if (currentMode === 'global') {
    return hasRenderableGraphData(activeGraphData)
  }

  return qaGraphReady && hasRenderableGraphData(activeGraphData)
}
