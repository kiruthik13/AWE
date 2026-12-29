using System.Net.Http.Headers;
using System.Net.Http.Json;
using System.Text.Json;

// Sample external .NET application demonstrating Invoice Management integration with AWE.
// Usage:
//   set AWE_BASE_URL=http://localhost:5000/api/v1
//   set AWE_TOKEN=<bearer-jwt-from-/auth/dev-token-or-oidc>
//   dotnet run

var baseUrl = (Environment.GetEnvironmentVariable("AWE_BASE_URL") ?? "http://localhost:5000/api/v1").TrimEnd('/');
var token = Environment.GetEnvironmentVariable("AWE_TOKEN");

if (string.IsNullOrWhiteSpace(token))
{
    Console.WriteLine("Set AWE_TOKEN environment variable to run the live Invoice integration demo.");
    return;
}

using var http = new HttpClient { BaseAddress = new Uri($"{baseUrl}/") };
http.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

// 1. Discover published workflows
Console.WriteLine("1) Discovering published workflows...");
var workflows = await http.GetFromJsonAsync<JsonElement>("integration/workflows");
var items = workflows.GetProperty("items");
if (items.GetArrayLength() == 0)
{
    Console.WriteLine("No published workflows found for this tenant.");
    return;
}

var wf = items[0];
var wfDefId = wf.GetProperty("id").GetInt64();
Console.WriteLine($"   Found: [{wfDefId}] {wf.GetProperty("code").GetString()} v{wf.GetProperty("version").GetInt32()}");

// 2. Start workflow with idempotent request_key
var invoiceRef = $"INV-2026-{DateTime.UtcNow:HHmmss}";
var requestKey = $"req-{invoiceRef}";
Console.WriteLine($"2) Starting workflow for {invoiceRef} (request_key={requestKey})...");

var startResp = await http.PostAsJsonAsync("integration/workflows/start", new
{
    workflowDefId = wfDefId,
    businessRef = invoiceRef,
    requestKey,
    defaultPriority = 3
});
startResp.EnsureSuccessStatusCode();
var instance = await startResp.Content.ReadFromJsonAsync<JsonElement>();
var instanceId = instance.GetProperty("id").GetInt64();
Console.WriteLine($"   Started Workflow Instance ID = {instanceId}, Status = {instance.GetProperty("status").GetString()}");

// 3. Demonstrate idempotency by sending the SAME request_key again
var retryResp = await http.PostAsJsonAsync("integration/workflows/start", new
{
    workflowDefId = wfDefId,
    businessRef = invoiceRef,
    requestKey,
    defaultPriority = 3
});
retryResp.EnsureSuccessStatusCode();
var retryInstance = await retryResp.Content.ReadFromJsonAsync<JsonElement>();
Console.WriteLine($"3) Idempotent retry returned Instance ID = {retryInstance.GetProperty("id").GetInt64()} (expected {instanceId})");

// 4. Retrieve current activity
var currentAct = await http.GetFromJsonAsync<JsonElement>($"integration/workflow-instances/{instanceId}/current-activity");
Console.WriteLine($"4) Current Activity: {currentAct.GetProperty("stepCode").GetString()} - {currentAct.GetProperty("activityName").GetString()} ({currentAct.GetProperty("status").GetString()})");

// 5. Retrieve full execution history
var history = await http.GetFromJsonAsync<JsonElement>($"integration/workflow-instances/{instanceId}/history");
Console.WriteLine($"5) Progress: {history.GetProperty("progressPercent").GetInt32()}% | Activities: {history.GetProperty("activities").GetArrayLength()}");
Console.WriteLine("Invoice integration demo completed successfully.");
