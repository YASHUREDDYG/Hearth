# Setting Up GitHub Pages for Hearth

This guide documents the step-by-step setup instructions for hosting the **Hearth** landing page and documentation via GitHub Pages.

---

## Deployment Options

There are two primary methods for serving the `/docs` directory via GitHub Pages:

---

### Option A: Automated GitHub Actions Deployment (Recommended)

Hearth includes a pre-configured workflow at `.github/workflows/deploy-pages.yml`. This automatically builds and publishes the website whenever changes are pushed to the `main` branch.

#### Step-by-Step Setup:
1. Navigate to your GitHub repository: `https://github.com/yashwanth4545/Hearth`.
2. Click on **Settings** (top navigation tab).
3. In the left sidebar under the **Code and automation** section, click **Pages**.
4. Under **Build and deployment**:
   - Set **Source** to **GitHub Actions**.
5. Save your settings.
6. Push a commit to the `main` branch or trigger the workflow manually under the **Actions** tab by selecting **Deploy Hearth Website to GitHub Pages** → **Run workflow**.

---

### Option B: Deploying Directly from the `/docs` Folder on `main`

If you prefer GitHub Pages to directly serve the `/docs` folder without GitHub Actions jobs:

#### Step-by-Step Setup:
1. Navigate to your GitHub repository **Settings** → **Pages**.
2. Under **Build and deployment**:
   - Set **Source** to **Deploy from a branch**.
   - Under **Branch**, select `main` from the dropdown.
   - Select `/docs` as the target folder.
3. Click **Save**.
4. GitHub Pages will build and deploy the site within 1–2 minutes.

---

## Published URL Format

Once deployed, your Hearth website will be live at:

- **Default URL**: `https://yashwanth4545.github.io/Hearth/`
- **Custom Domain (Optional)**: If configured under repository Settings → Pages → Custom domain (e.g. `hearth.app`).

---

## Local Verification & Development

To preview the website locally before pushing:

1. Navigate to the `docs/` folder in your terminal or file explorer.
2. Open `index.html` directly in any web browser, or launch a simple local HTTP server:
   ```bash
   npx serve docs
   # or using Python:
   python -m http.server 8000 --directory docs
   ```
3. Open `http://localhost:8000` to verify:
   - Hero section liquid wave animations (`site-app.js`).
   - Responsive layout down to mobile viewports (`site-styles.css`).
   - FAQ accordion interactive toggling.
   - 404 page rendering (`404.html`).

---

## Troubleshooting

- **4404 / Page Not Found on GitHub Pages**: Ensure the repository settings specify either **GitHub Actions** or **`/docs` folder on `main` branch**.
- **Styles or Scripts Not Loading**: Verify relative paths (`site-styles.css` and `site-app.js`) without leading slashes.
- **Workflow Permission Errors**: Ensure repository Settings → Actions → General → **Workflow permissions** is set to *Read and write permissions*.
