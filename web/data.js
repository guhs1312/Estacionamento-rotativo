// All locations and availability values are fictional presentation data.
window.PARKING_DATA = {
  origin: { x: 300, y: 300, label: "Centro, Vila Serena" },
  destinations: [
    { name: "Praça da Matriz", neighborhood: "Centro", x: 230, y: 260 },
    { name: "Hospital Municipal", neighborhood: "Vila Nova", x: 120, y: 470 },
    { name: "Shopping Center", neighborhood: "Jardim América", x: 470, y: 110 },
    { name: "Praça da Sé", neighborhood: "Centro", x: 450, y: 480 },
    { name: "Av. Paulista, 1000", neighborhood: "Bela Vista", x: 540, y: 300 }
  ],
  cashPoints: [
    {
      id: "mercado-vila-serena",
      name: "Mercado Vila Serena",
      address: "Rua Itapuã, 82 · Centro",
      distanceFromOrigin: 180,
      instructions: "Apresente o código demonstrativo no caixa e informe o período desejado."
    },
    {
      id: "quiosque-da-matriz",
      name: "Quiosque da Matriz",
      address: "Praça da Matriz, 8 · Centro",
      distanceFromOrigin: 320,
      instructions: "Mostre o resumo fictício ao atendente. Não é um ponto de pagamento real."
    }
  ],
  locations: [
    {
      id: "central",
      zone: "A",
      name: "Estacionamento Central",
      address: "Rua Itapuã, 140",
      neighborhood: "Centro",
      hours: "Seg a sáb, 7h às 22h",
      hourlyRate: 6,
      x: 150,
      y: 330,
      total: 30,
      occupied: 18,
      unavailable: 1,
      feature: "Coberto"
    },
    {
      id: "matriz",
      zone: "B",
      name: "Park Matriz",
      address: "Av. Tupi, 250",
      neighborhood: "Centro",
      hours: "Todos os dias, 24 horas",
      hourlyRate: 7.5,
      x: 240,
      y: 140,
      total: 45,
      occupied: 43,
      unavailable: 2,
      feature: "24 horas"
    },
    {
      id: "acacias",
      zone: "C",
      name: "Garagem Acácias",
      address: "Rua das Acácias, 45",
      neighborhood: "Jardim das Flores",
      hours: "Seg a sex, 7h às 20h",
      hourlyRate: 5,
      x: 380,
      y: 300,
      total: 40,
      unknown: true,
      feature: "Coberto"
    },
    {
      id: "shopping",
      zone: "D",
      name: "Shopping Center Parking",
      address: "Av. das Nações, 900",
      neighborhood: "Jardim América",
      hours: "Todos os dias, 10h às 22h",
      hourlyRate: 8,
      x: 510,
      y: 150,
      total: 120,
      occupied: 85,
      unavailable: 5,
      feature: "Acesso ao shopping"
    },
    {
      id: "hospital",
      zone: "E",
      name: "Estacionamento Hospital",
      address: "Rua Pará, 60",
      neighborhood: "Vila Nova",
      hours: "Todos os dias, 24 horas",
      hourlyRate: 6.5,
      x: 200,
      y: 500,
      total: 60,
      occupied: 52,
      unavailable: 3,
      feature: "24 horas"
    },
    {
      id: "bahia",
      zone: "F",
      name: "Garagem Bahia",
      address: "Rua Bahia, 330",
      neighborhood: "Vila Serena",
      hours: "Seg a sáb, 6h às 21h",
      hourlyRate: 5.5,
      x: 530,
      y: 470,
      total: 35,
      occupied: 35,
      unavailable: 0,
      feature: "Acesso fácil"
    },
    {
      id: "se",
      zone: "G",
      name: "Estapark Sé",
      address: "Praça da Sé, 12",
      neighborhood: "Centro",
      hours: "Todos os dias, 24 horas",
      hourlyRate: 7,
      x: 400,
      y: 520,
      total: 25,
      occupied: 20,
      unavailable: 1,
      feature: "24 horas"
    },
    {
      id: "goias",
      zone: "H",
      name: "Estacionamento Goiás",
      address: "Rua Goiás, 120",
      neighborhood: "Vila Serena",
      hours: "Seg a sáb, 7h às 19h",
      hourlyRate: 4.5,
      x: 150,
      y: 605,
      total: 50,
      occupied: 22,
      unavailable: 0,
      feature: "Menor tarifa"
    }
  ]
};
