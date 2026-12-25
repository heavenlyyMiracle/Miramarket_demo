const proxy = {
  "^/(api/|oauth2/authorization/google$|images/default-avatar[.]png$)": {
    target: process.env.API_URL || "http://localhost:8080",
    changeOrigin: true,
  },
};
export default { server: { proxy }, preview: { proxy } };
