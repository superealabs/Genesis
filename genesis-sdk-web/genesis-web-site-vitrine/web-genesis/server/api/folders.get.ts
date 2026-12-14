export default defineEventHandler(event => {
  assertLocalFoldersAllowed()
  return listFolders(getQuery(event).path as string | undefined)
})
