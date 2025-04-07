package com.dualexec.gitbot;

import okhttp3.*;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;

public class LocalLLMClient {

    public static void main(String[] args) throws Exception {

        OkHttpClient httpClient = new OkHttpClient.Builder()
                .connectTimeout(60, TimeUnit.SECONDS)   // connect timeout
                .readTimeout(60, TimeUnit.SECONDS)      // read timeout
                .writeTimeout(60, TimeUnit.SECONDS)     // write timeout
                .build();

        String url = "http://192.168.2.138:11434/api/generate"; // or your actual endpoint

        String prompt = "The following words are extracted from a programminglanguage commit, where this words are in removed lines or files. Could you give me a deep analyze what was the context of this commit or what it is about. Bidder circumstances Group Given introduction unstack overpaying auction ipython trend across Bidding wikipedia flashbots Generating assumption Inline language suggests understand suggestested Obviously upward reaction compatible paper fairly adapted shocks improvement catches popular shifted fillna offer Instead historic realised somewhere dataframe averse noise noisy comparison premium Transitioning title interpret sense jupyter outbid Affine dcmitype drives nonstategic whatever basefee PUBLIC market Bonus Probably strategic ecosystem METRICS allowing robust determinant median xmlns mirrors appears ranked mainly unsurprisingly truth moves favour truer pattern Ethereum stderr linalg tends Komorowski BASEFEE often inertia declares rates pygments statistics observe unaware percentiles nbconvert lockstep normalize Agent associate Oracles eviction Poisson posting determining failings transform quotes quoted userpool competing subclass reflexive demand outbidding takes estimated estimator Share diagrams behalf Atrocity Recently supply tamed center ipynb upwards shares middle strategies profits anchor reflexivity boundary collateralised obtains Station pools investigate fractions neutral strange manner Miner hurry constants Prefers couple ORACLE underestimate submitted INITIAL coherent counts drawn closely unequal Brownian motion Obtain representation thousand representative effective Their There These ethereum Despite spawned computation subclassed hovering users dispel Sticky submit admissible Waiting arxiv extremely Sequence TRANSACTIONS induce Should square kernelspec although scenarios intuition distributional TRANSACTION Transaction significant situations stickiness payoff Mixed discouraged situation overall Transactions Taking experience cells preferences decreases empties decided pyplot decreasing estimate proposal willing vairable precise everyone fluctuations mostly heterogeneous operating rough wants epsilon Strategic hurried rolling normalisation stubbornly compared obviously priced prices picking Price Percent sufficiently biased frontrunning followers decide familiar patterns underbid Roughgarden stablization translate observations possess zeros bubbles Backend Finally pcfab DOCTYPE auctions mimetype Notably phenomenon inducing steep Block Bubbly percentile distributed synthesis border systemic bounded formatted proportion plain While outcomes Flashbots accumulated papers Chain orange mathdefault stick tbody arange transact scaled overpay follows shifts suppose vertical regime regimes faced analysed wisdon DEXes simplified arbitraging grows gross inherently tracks efficiently spawn Concretely numpy ought pulled Associate maximise movement recommendation dapps trends scarce notebook potentially reproduce adjusts instantiate defines Scenario MEDIUM strat oracles speed Graphics Since txpool Meanwhile typing Figure Shares Averse clearing increasingly scale Lomax simplification imprecise reaches equalises envisioned wakeup looked Foundation worth worse tooling crisis largest world falls exhibit barnabemonnot estimations simulate basing comparing inclusion doldrums Extractable respectively quite Expects efdcd ffffff Everything Reset mechanism research Simulation turning competitive Although presents practice Request presence samples discuss evicted Subplot follower induces series overquote linejoin simulations adverse timroughgarden uniform normalized quote isinstance bidding shuffle constant oracle towards distinct Exception transitional stable concern expectation December observed observes benefit yields underscoring decimal lines matplotlib factor bidders opacity Number normalising seaborn groupby closer concrete xtick focus particularly linecap standalone valued Between Under equalise geometric indeed targetted clearly Legacy collect takeaways senders nonstrat complex Before especially downwards exhibition twitter allocate regarding naturally poisson super shift ytick ethresear amplify activity behaviours realistic realpath thead Normalized represent explain evident reasoning Robust ratios nbformat thought analogous miter Pareto alleviate natural behaviour oblivious taking Export stationary themselves scaling black lowers mixed exporter follow Seeing Nethermind small Python laggy simulation Sender overperform Users hypothesis nbviewer validity chasing launch ACCEPTABLE three computed lexer Value believe reaching attribute imagine involving significantly columns Demand Consider xlink SIMPLE Mirroring selected Created price agency interact dtype legend introduce strong sample stroke Image Frame exlain smooth pardir casting opposite participate underperform measures unincluded rmses Inclusion minium Incentives codemirror Optimistic mining useful slightly Boundary Record overbids reduction affine sudden naive excessively hover contrary contrast Instantiate simulator pareto clever Blocks entirely acting Final Matplotlib miners Michał choose xlabel ORACLES sigma interesting SIMULATION supposed Suppose estimation hovers refer Whenever Daian Median reproduces markdown Medium extracting choice cccccc notebooks transition kwargs Still pandas focusing increases mentioned profit scarcity creativecommons occupying suggest"; // this can come from user input or anywhere else

// Create JSON request with a multi-line string (text block)
        String requestJson = """
                {
                    "model": "deepseek-r1",
                    "prompt": "%s",
                    "max_tokens": 1000
                }
                """.formatted(prompt);

        // Make the request
        RequestBody body = RequestBody.create(
                requestJson, MediaType.parse("application/json; charset=utf-8")
        );
        Request request = new Request.Builder()
                .url(url)
                .post(body)
                .build();

        // Open the streaming response
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new RuntimeException("Unexpected code " + response);
            }

            // Because the server streams chunks line-by-line, read them line by line:
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(response.body().byteStream(), "UTF-8")
            );

            StringBuilder allText = new StringBuilder();
            String line;
            boolean done = false;

            while ((line = reader.readLine()) != null && !done) {
                System.out.println("Chunk: " + line);
                // Each line is a separate JSON object
                JSONObject chunkJson = new JSONObject(line);

                String chunkText = chunkJson.optString("response", "");
                allText.append(chunkText);

                // If done == true, the server says it's finished
                done = chunkJson.optBoolean("done", false);
            }

            // allText now contains the entire text
            System.out.println("Final Combined Text: " + allText.toString());
        }
    }
}
