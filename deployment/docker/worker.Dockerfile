FROM mcr.microsoft.com/dotnet/runtime:10.0 AS base
WORKDIR /app

FROM mcr.microsoft.com/dotnet/sdk:10.0 AS build
WORKDIR /src
COPY AWE.slnx ./
COPY src/AWE.Domain/AWE.Domain.csproj src/AWE.Domain/
COPY src/AWE.Application/AWE.Application.csproj src/AWE.Application/
COPY src/AWE.Infrastructure/AWE.Infrastructure.csproj src/AWE.Infrastructure/
COPY src/AWE.Worker/AWE.Worker.csproj src/AWE.Worker/
RUN dotnet restore src/AWE.Worker/AWE.Worker.csproj
COPY src/ src/
RUN dotnet publish src/AWE.Worker/AWE.Worker.csproj -c Release -o /app/publish --no-restore

FROM base AS final
WORKDIR /app
COPY --from=build /app/publish .
ENTRYPOINT ["dotnet", "AWE.Worker.dll"]
