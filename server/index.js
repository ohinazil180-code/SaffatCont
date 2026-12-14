// Verifies a Firebase login, then returns a Stream token for that user.
// The Stream SECRET lives only in the environment variables on Render.
const express = require('express');
const admin = require('firebase-admin');
const { StreamChat } = require('stream-chat');

admin.initializeApp({
  credential: admin.credential.cert(JSON.parse(process.env.FIREBASE_SERVICE_ACCOUNT)),
});

const stream = StreamChat.getInstance(process.env.STREAM_API_KEY, process.env.STREAM_API_SECRET);

const app = express();
app.use(express.json());

app.get('/', (_req, res) => res.send('SaFFAtChAt token server is running'));

app.post('/token', async (req, res) => {
  try {
    const header = req.headers.authorization || '';
    const idToken = header.replace('Bearer ', '');
    const decoded = await admin.auth().verifyIdToken(idToken);

    const name = String(req.body?.name || decoded.name || 'User').slice(0, 60);
    const image = decoded.picture || '';

    await stream.upsertUser({ id: decoded.uid, name, image });
    const token = stream.createToken(decoded.uid);
    res.json({ token });
  } catch (e) {
    console.error('token error:', e.message);
    res.status(401).json({ error: 'unauthorized' });
  }
});

const port = process.env.PORT || 10000;
app.listen(port, () => console.log('listening on', port));
